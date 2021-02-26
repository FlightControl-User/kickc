// Implements functions for static and dynamic memory management for VERA VRAM memory.

#include <cx16.h>
#include <cx16-vera.h>
#include <cx16-veramem.h>

byte vera_heap_ram_bank = 63; // Upper ram bank of CX16 512K system.

struct vera_heap_segment vera_heap_segments[16];


// vera heap

dword vera_heap_segment_init( byte segmentid, dword base, dword size ) {
    struct vera_heap_segment *segment = &vera_heap_segments[segmentid];
    segment->size = size;
    segment->base_address = base;
    segment->ceil_address = base+size;
    segment->next_address = base;
    segment->head_block = 0x0000;
    segment->tail_block = 0x0000;
    return segment->ceil_address;
}

void vera_heap_base_address_set(struct vera_heap_segment *segment, dword base_address) {
    segment->base_address = base_address;
}

void vera_heap_ceil_address_set(struct vera_heap_segment *segment, dword ceil_address) {
    segment->ceil_address = ceil_address;
}

dword vera_heap_address(struct vera_heap_segment *segment, dword size) {
    // TODO: handle out of memory (return 0).
    dword last_address = segment->next_address;
    dword next_address = last_address + size;
    // if (next_address > segment->ceil_address) // TODO: fragment
    dword ceil_address = segment->ceil_address; // TODO: fragment
    if (next_address > ceil_address)
        return 0; 
    segment->next_address = next_address;
    return last_address;
}

dword vera_heap_block_address_get(struct vera_heap *block) {
    return (dword)block->address | ((block->size & VERA_HEAP_ADDRESS_16)?0x10000:0x00000);
}

dword vera_heap_block_size_get(struct vera_heap *block) {
    return (block->size & ~VERA_HEAP_SIZE_16)?0x10000:0x00000 | block->size;
}

word vera_heap_block_is_empty(struct vera_heap *block) {
    word sz = block->size;
    return (sz & ~VERA_HEAP_EMPTY);
}

void vera_heap_block_address_set(struct vera_heap *block, dword *address) {
    dword addr = *address;    
    word ad_lo = <(addr); //TODO fragment
    word ad_hi = >(addr);
    block->address = ad_lo;
    block->size = (block->size & ~VERA_HEAP_ADDRESS_16) | ad_hi?VERA_HEAP_ADDRESS_16:0;
}

void vera_heap_block_size_set(struct vera_heap *block, dword *size) {
    dword sz = *size;
    word sz_lo = <sz;
    word sz_hi = >sz;
    block->size = (block->size & ~VERA_HEAP_SIZE_MASK) | sz_lo & VERA_HEAP_SIZE_MASK;
    block->size = (block->size & ~VERA_HEAP_SIZE_16) | sz_hi?VERA_HEAP_SIZE_16:0;
}

void vera_heap_block_empty_set(struct vera_heap *block, byte empty) {
    block->size = (block->size & ~VERA_HEAP_EMPTY) | empty?VERA_HEAP_EMPTY:0;
}

void vera_heap_ram_bank_set(byte ram_bank) {
    vera_heap_ram_bank = ram_bank;
}

struct vera_heap *vera_heap_block_free_find(struct vera_heap_segment *segment, dword size) {
    struct vera_heap *block = segment->head_block;
    while(block) {
        if(vera_heap_block_is_empty(block)) {
            if(size==vera_heap_block_size_get(block))
                return block;
        }
        block = block->next;
    }
    return 0x0000;
}

dword vera_heap_malloc(byte segmentid, word size) {

	dword address;
	struct vera_heap *block;
    struct vera_heap_segment *segment = &(vera_heap_segments[segmentid]);

    // Configure the correct bank to access the heap.
    byte cx16_ram_bank_current = cx16_ram_bank(vera_heap_ram_bank);


	if (!size) {
        cx16_ram_bank(cx16_ram_bank_current);
		return 0;
    }
    // Validate if size is a multiple of 32!
    word size_test = size;
    size_test >>=5;
    size_test <<=5;
    if (size!=size_test) {
        cx16_ram_bank(cx16_ram_bank_current);
        return 0;
    }

    // Search for an existing free block of vram memory in vera.
	block = vera_heap_block_free_find(segment, size);
	if (block) {
        vera_heap_block_empty_set(block, 0);
        cx16_ram_bank(cx16_ram_bank_current);
		return (vera_heap_block_address_get(block));
	}

    // There is no free block, so we need to allocate a new memory block in vera.
	address = vera_heap_address(segment, size);
	if (address == 0) {
        cx16_ram_bank(cx16_ram_bank_current);
		return 0;
	}

    struct vera_heap *head_block = segment->head_block;
    // If the first block ever, en setup the head and start from A000.
	if (head_block==0x0000) {
        segment->head_block = 0xA000;
        segment->tail_block = 0xA000;
        block = 0xA000;
        block->next = 0x0000;
        block->prev = 0x0000;
    } else {
        // Increase the heap size (increase vera_heap_tail_block).
        block = segment->tail_block; // TODO: fragment
        block += sizeof(struct vera_heap); // TODO: fragment
        struct vera_heap *tail_block = segment->tail_block; //TODO: error or fragment
        block->prev = tail_block;
        tail_block->next = block;
        segment->tail_block = block;
        block->next = 0x0000;
    }
    
    vera_heap_block_address_set(block, &address);
    vera_heap_block_size_set(block, &size);
    vera_heap_block_empty_set(block, 0);

    cx16_ram_bank(cx16_ram_bank_current);
	return address;
}

// mem copy

// Copy block of memory (from VRAM to VRAM)
// Copies the values from the location pointed by src to the location pointed by dest.
// The method uses the VERA access ports 0 and 1 to copy data from and to in VRAM.
// - vdest: pointer to the location to copy to. Note that the address is a dword value!
// - vsrc: pointer to the location to copy from. Note that the address is a dword value!
// - num: The number of bytes to copy
void vera_cpy_vram_vram(dword vsrc, dword vdest, dword num ) {

    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <(<vsrc);
    *VERA_ADDRX_M = >(<vsrc);
    *VERA_ADDRX_H = VERA_INC_1 | <(>vsrc);

    // Select DATA1
    *VERA_CTRL |= VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <(<vdest);
    *VERA_ADDRX_M = >(<vdest);
    *VERA_ADDRX_H = VERA_INC_1 | <(>vdest);

    // Transfer the data
    for(dword i=0; i<num; i++) {
        *VERA_DATA1 = *VERA_DATA0;
        }
}

// Copy block of banked internal memory (256 banks at A000-BFFF) to VERA VRAM.
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination in VRAM.
// - vdest: absolute address in VERA VRAM
// - bsrc: absolute address in the banked RAM of the CX16
// - num: dword of the number of bytes to copy
// Note: This function can switch RAM bank during copying to copy data from multiple RAM banks.
void vera_cpy_bank_vram(dword bsrc, dword vdest, dword num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <(<vdest);
    *VERA_ADDRX_M = >(<vdest);
    *VERA_ADDRX_H = <(>vdest);
    *VERA_ADDRX_H |= VERA_INC_1;

    byte bank = (byte)(((((word)<(>bsrc)<<8)|>(<bsrc))>>5)+((word)<(>bsrc)<<3));

    byte* addr = ((<bsrc)&0x1FFF); // strip off the top 3 bits, which are representing the bank of the word!
    addr += 0xA000;
    cx16_ram_bank(bank); // select the bank
    for(dword i=0; i<num; i++) {
        if(addr == 0xC000) {
            bank++;
            cx16_ram_bank(bank); // select the bank
            addr = 0xA000;
        }
        *VERA_DATA0 = *addr;
        addr++;
    }
}
