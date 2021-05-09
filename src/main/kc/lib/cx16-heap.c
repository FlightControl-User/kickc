#include <stdio.h>
#include <string.h>
#include "cx16-heap.h"

/**
 * Header Block layout.
 * Contains 16 bit condensed pointer to data header.
 * Contains size of data header.
 * Contains condensed pointers to next and previous header blocks.
 */
struct HEAP_HEADER {
	heap_header_address data;
	heap_size size;
	heap_header_address next;
	heap_header_address prev;
};

struct HEAP_HEADER heap_header;
typedef struct HEAP_HEADER* heap_header_ptr;

heap_segment heap_segments[10];

/**
* Unpack bank
*/
heap_bank heap_unpack_bank(heap_header_address address) {
	// return (heap_bank)((address & 0xFC00) >> 10);
	return (heap_bank)(>address) >> 2;
}

/**
* Pack bank
*/
heap_header_address heap_pack_bank(heap_header_address address, heap_bank bank) {
	return (address & ~0xFC00) | (heap_header_address)bank << 10;
}

/**
* Get pointer
*/
heap_header_ptr heap_header_get(heap_header_address address) {
	// printf("heap_header_get address:%p\n",address);
	unsigned char bank = heap_unpack_bank(address);
	cx16_ram_bank(bank);
	/* bank */
	// ...
	// printf("heap_header_get bank:%p\n",bank);
	heap_header_address heap_address = address;
	heap_address &= 0x03FF;
	heap_address = heap_address << 3;
	heap_header_ptr ptr = (heap_header_ptr)(heap_address+0xA000);
	return ptr;
}

/**
* Get data header pointer with offset
*/
heap_header_ptr heap_header_offset_get(heap_header_address address, unsigned int offset) {
	unsigned char bank = heap_unpack_bank(address);
	/* bank */
	// ...
	heap_header_address heap_address = address;
	heap_address &= 0x03FF;
	heap_address = heap_address << 3;
	cx16_ram_bank(bank);
	heap_header_ptr ptr = (heap_header_ptr)(heap_address);
	return ptr;
}

/**
* Get data header pointer
*/
heap_ptr heap_data_get(heap_header_address address) {
	/* bank */
	// ...
	heap_header_address data_address = heap_header_get(address)->data;
	heap_bank bank = heap_unpack_bank(data_address);
	//printf("data address: $%04p, bank: $%02p\n", data_address, bank);
	data_address &= 0x03FF;
	data_address = data_address << 3;
	cx16_ram_bank(bank);
	heap_ptr ptr = (heap_ptr)(data_address+0xA000);
	return ptr;
}


/**
* Get size
*/
heap_size heap_header_size_get(heap_header_address address) {
	/* bank */
	// ...
	char oldbank = cx16_ram_bank_get();
	heap_size size = heap_header_get(address)->size;
	cx16_ram_bank(oldbank);
	size = size << 3;
	return size;
}

/**
* Insert header in List
*/
heap_header_address heap_header_list_insert(heap_header_address *list, heap_header_address header) {

	// Missing ASM fragment Fragment not found _deref_pwuz1_neq_vwuc1_then_la1. Attempted variations _deref_pwuz1_neq_vwuc1_then_la1 _deref_pwuz1_neq_vduc1_then_la1 _deref_pwuz1_neq_vdsc1_then_la1
	// if (*list == 0xffff) {
	if (*list == 0xffff) {
		// empty list
		*list = header;
		// Missing ASM fragment Fragment not found pwuz1_derefidx_vbuc1=_deref_pwuz2. Attempted variations pwuz1_derefidx_vbuc1=_deref_pwuz2 pwuz1_derefidx_vbsc1=_deref_pwuz2 pwuz1_derefidx_vwuc1=_deref_pwuz2 pwuz1_derefidx_vwsc1=_deref_pwuz2 pwuz1_derefidx_vduc1=_deref_pwuz2 pwuz1_derefidx_vdsc1=_deref_pwuz20
		heap_header_get(*list)->prev = *list;
		heap_header_get(*list)->next = *list;
	}

	// Get last node
	heap_header_address end = heap_header_get(*list)->prev;
	heap_header_address beg = *list;

	// Add node to end of list
	heap_header_get(end)->next = header;
	heap_header_get(header)->prev = end;
	heap_header_get(beg)->prev = header;
	heap_header_get(header)->next = beg;

	return header;
}


/**
* Remove header from List
*/
heap_header_address heap_header_list_remove(heap_header_address *list, heap_header_address header) {

	// error: Unknown fragment for statement [671] if(*heap_header_list_remove::list#10!=$ffff) goto heap_header_list_remove::@1
	// Missing ASM fragment Fragment not found _deref_pwuz1_neq_vwuc1_then_la1. Attempted variations _deref_pwuz1_neq_vwuc1_then_la1 _deref_pwuz1_neq_vduc1_then_la1 _deref_pwuz1_neq_vdsc1_then_la1
	// if (*list == 0xffff) {
	if (*list == 0xffff) {
		// empty list
		return *list;
	}

	heap_header_address anchor = *list;
	heap_header_address end = *list;

	if (*list == heap_header_get(*list)->next) {
		// the free make the list empty
		*list = 0xffff;
		return *list;
	}

	// the free makes the first header if the list change!
	// error: Unknown fragment for statement [685] *heap_header_list_remove::list#10 = ((word*)heap_header_list_remove::$28)[OFFSET_STRUCT_BLOCK_NEXT]
	// Missing ASM fragment Fragment not found _deref_pwuz1=pwuz2_derefidx_vbuc1. Attempted variations _deref_pwuz1=pwuz2_derefidx_vbuc1 _deref_pwuz1=pwuz2_derefidx_vbsc1 _deref_pwuz1=pwuz2_derefidx_vwuc1 _deref_pwuz1=pwuz2_derefidx_vwsc1 _deref_pwuz1=pwuz2_derefidx_vduc1 _deref_pwuz1=pwuz2_derefidx_vdsc1
	if (header == *list) *list = heap_header_get(*list)->next;

	// bram_heap_ptr list2 = heap_header_get(list)->next;
	// if (header == list) *list_ptr = list2;

	do {
		if (anchor == header) {
			// error: Unknown fragment for statement [699] ((word*)heap_header_list_remove::$32)[OFFSET_STRUCT_BLOCK_NEXT] = ((word*)heap_header_list_remove::$31)[OFFSET_STRUCT_BLOCK_NEXT]
			// Missing ASM fragment Fragment not found pwuz1_derefidx_vbuc1=pwuz2_derefidx_vbuc1. Attempted variations pwuz1_derefidx_vbuc1=pwuz2_derefidx_vbuc1 pwuz1_derefidx_vbsc1=pwuz2_derefidx_vbsc1 pwuz1_derefidx_vwuc1=pwuz2_derefidx_vwuc1 pwuz1_derefidx_vwsc1=pwuz2_derefidx_vwsc1 pwuz1_derefidx_vduc1=pwuz2_derefidx_vduc1 pwuz1_derefidx_vdsc1=pwuz2_derefidx_vdsc1			
			heap_header_get(heap_header_get(anchor)->prev)->next = heap_header_get(anchor)->next;
			heap_header_get(heap_header_get(anchor)->next)->prev = heap_header_get(anchor)->prev;
			return anchor;
		}
		anchor = heap_header_get(anchor)->next;
	} while (anchor != end);

	return 0xffff;
}

void heap_print(char prefix, heap_header_address list) {

	if (list == 0xffff) return;
	heap_header_address header = list;
	heap_header_address end = list;
	printf("%c:", prefix);
	do {
		printf("%04x[%u,%04x", header, heap_header_size_get(header), heap_header_get(header)->data );
		if(heap_header_get(header)->data) {
			printf("\"%s\"", (char*)heap_data_get(header));
		} else {
			printf("");
		}
		printf(",%04x,%04x] ", heap_header_get(header)->next, heap_header_get(header)->prev );
		header = heap_header_get(header)->next;
	} while (header != end);
	printf("\n");
}


/**
 * Returns total allocation size, aligned to 8 bytes;
 */
inline heap_size heap_alloc_size(heap_size size) {
	return ((size - 1) >> 3) + 1;
}



heap_header_address heap_header_add(heap_segment_ptr s, heap_size size) {

	// Missing ASM fragment Fragment not found _deref_pwuc1=_deref_pwuc1_minus_vwuz1. Attempted variations _deref_pwuc1=_deref_pwuc1_minus_vwuz1
	s->heapTop -= size;
	// bram_heap_ptr heapTop = s->heapTop;
	// heapTop -= size;
	// s->heapTop = heapTop;
	heap_header_address header = s->headerTop;
	// printf("headerTop: $%p\n", (word)(s->headerTop));
	// printf("heaptop: $%x\n", (word)(s->heapTop));
	// heap_header_get(header)->data = s->heapTop;
	// printf("header: $%p\n", header);
	heap_header_get(header)->data = s->heapTop;
	// printf("data: $%p\n", header->data);
	heap_header_get(header)->size = size;
	// Missing ASM fragment Fragment not found _deref_pwuc1=_deref_pwuc1_plus_1. Attempted variations _deref_pwuc1=_deref_pwuc1_plus_1
	// s->headerTop += 1; // add 8 aligned bytes
	heap_header_address headerTop = s->headerTop;
	headerTop += 1; 
	s->headerTop = headerTop; // add 8 aligned bytes 
	return header;
}

/**
 * Splits the header on two, returns the pointer to the smaller sub-header.
 */
heap_header_address heap_header_split(heap_segment_ptr s, heap_header_address header, heap_size size) {

	heap_header_address freeBlock = 0;

	if (s->idleList != 0xffff) {
		freeBlock = heap_header_list_remove(&s->idleList, heap_header_get(s->idleList)->prev);
	}
	else {
		freeBlock = heap_header_add(s, 0); // this should never happen
	}

	// Add the freeBlock to the freeList
	heap_header_get(freeBlock)->data = (heap_header_get(header)->data) + size;
	heap_header_get(freeBlock)->size = heap_header_get(header)->size - size;
	heap_header_list_insert(&s->freeList, freeBlock);


	return header;
}

/**
 * Whether this header can be split.
 */
heap_size heap_header_can_split(heap_header_address header, heap_size size) {
	// error: Unknown fragment for statement [859] heap_header_can_split::$5 = ((word*)heap_header_can_split::$4)[OFFSET_STRUCT_BLOCK_SIZE] - heap_header_can_split::size#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_minus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_minus_vwuz3
	// return (heap_size)(heap_header_get(header)->size - size) > 0;
	heap_size ret = ((heap_header_ptr)heap_header_get(header))->size;
	ret -= size;
	return ret;
}

/**
 * Allocates a header from the list, splitting if needed.
 */
heap_header_address heap_header_list_allocate(heap_segment_ptr s, heap_header_address header, heap_size size) {
	// Split the larger header, reusing the free part.
	if (heap_header_can_split(header, size)) {
		header = heap_header_split(s, header, size);
	}

	// Insert adjusted and now used header in heapList;
	heap_header_list_remove(&s->freeList, header);
	heap_header_list_insert(&s->heapList, header);
	heap_header_get(header)->size = size;

	return header;
}




/**
 * First-fit algorithm.
 */
heap_header_address heap_header_find_free(heap_segment_ptr s, heap_size size) {

	if (s->freeList == 0xffff) {
		return 0xffff;
	}

	heap_header_address header = s->freeList;
	heap_header_address end = s->freeList;

	do {
		// O(n) search.
		heap_size block_size = heap_header_get(header)->size;
		if (block_size < size) {
			header = heap_header_get(header)->next;
			continue;
		}

		// Found the header:
		return heap_header_list_allocate(s, header, size);
	} while (header != end);

	return 0xffff;
}





/**
 * Coalesces two adjacent blocks to the left.
 * The free header remains free, and the header to the left becomes unused.
 */
heap_header_address heap_header_coalesce_left(heap_segment_ptr s, heap_header_address freeBlock, heap_header_address header) {

	heap_header_address size_freeblock = heap_header_get(freeBlock)->size;
	heap_header_address size_block = heap_header_get(header)->size;

	// Detach freeBlock from freeList and add to unusedList.
	heap_header_list_remove(&s->freeList, freeBlock);
	heap_header_list_insert(&s->idleList, freeBlock);
	heap_header_get(freeBlock)->size = 0;
	heap_header_get(freeBlock)->data = 0;

	// error: Unknown fragment for statement [612] heap_header_coalesce_left::$10 = ((word*)heap_header_coalesce_left::$25)[OFFSET_STRUCT_BLOCK_SIZE] + heap_header_coalesce_left::size_freeblock#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_plus_vwuz300
	// heap_header_get(header)->size = heap_header_get(header)->size + size_freeblock;
	heap_size size = heap_header_get(header)->size;
	size += size_freeblock;
	heap_header_get(header)->size = size;

	return header;
}

/**
 * Coalesces two adjacent blocks to the right.
 * The free header remains free, and the header to the right becomes unused.
 */
heap_header_address heap_header_coalesce_right(heap_segment_ptr s, heap_header_address header, heap_header_address freeBlock) {

	heap_header_address size_freeblock = heap_header_get(freeBlock)->size;
	heap_header_address size_block = heap_header_get(header)->size;

	// Detach freeBlock from freeList and add to unusedList.
	heap_header_list_remove(&s->freeList, freeBlock);
	heap_header_list_insert(&s->idleList, freeBlock);
	heap_header_get(freeBlock)->size = 0;
	heap_header_get(freeBlock)->data = 0;


	// error: Unknown fragment for statement [662] heap_header_coalesce_right::$10 = ((word*)heap_header_coalesce_right::$28)[OFFSET_STRUCT_BLOCK_SIZE] + heap_header_coalesce_right::size_freeblock#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_plus_vwuz3
	// heap_header_get(header)->size = heap_header_get(header)->size + size_freeblock;

	heap_size size = heap_header_get(header)->size;
	size += size_freeblock;
	heap_header_get(header)->size = size;
	heap_header_get(header)->data -= size_freeblock;

	return header;
}

/**
 * Whether we should merge this header to the left.
 */
heap_header_address heap_header_can_coalesce_left(heap_segment_ptr s, heap_header_address header) {

	// Search the freeList if there is an address equal to the header address + free Block + size in the same bank!
	heap_header_address freeBlock = s->freeList;

	if (freeBlock == 0xffff) return 0xffff;

	heap_header_address freeAnchor = s->freeList;

	do {
		heap_size size = heap_header_get(header)->size;
		heap_header_address heapAddress = heap_header_get(header)->data + size;
		heap_header_address freeAddress = heap_header_get(freeBlock)->data;
		if (heapAddress == freeAddress) {
			return freeBlock;
		}
		freeBlock = heap_header_get(freeBlock)->next;
	} while (freeBlock != freeAnchor);

	return 0xffff;
}

/**
 * Whether we should merge this header to the right.
 */
heap_header_address heap_header_can_coalesce_right(heap_segment_ptr s, heap_header_address header) {

	// Search the freeList if there is an free header to the right in the same bank!
	heap_header_address freeBlock = s->freeList;

	if (freeBlock == 0xffff) return 0xffff;


	heap_header_address freeAnchor = s->freeList;

	do {
		heap_header_address heapAddress = heap_header_get(header)->data;
		heap_size size = heap_header_get(freeBlock)->size;
		heap_header_address freeAddress = heap_header_get(freeBlock)->data + size;
		if (freeAddress == heapAddress) {
			return freeBlock;
		}
		freeBlock = heap_header_get(freeBlock)->next;
	} while (freeBlock != freeAnchor);

	return 0xffff;
}



/**
 * Tries to find a header that fits.
 */
heap_header_address heap_header_find(heap_segment_ptr s, heap_size size) {
	return heap_header_find_free(s, size);
}


/**
 * defines a heap segment in cx16 bram with a begin and end bank in cx16 banked memory.
 */
heap_segment_ptr heap_segment_bram(unsigned char segment, heap_bank bottomBank, heap_bank topBank) {

	heap_segment_ptr s = &heap_segments[segment];

	// TODO: check bank conflicts over segments.0

	s->bottomBank = bottomBank;
	s->topBank = topBank;


	// s->heapTop = topBank * 8192 + 8192;
	// s->headerTop = bottomBank * 8192;

    s->freeList = 0xffff;
	s->idleList = 0xffff;
	s->heapList = 0xffff;
	s->headerTop = ((word)bottomBank << 10) | (0x0000 >> 3);
	s->heapTop = ((word)topBank << 10) | (0x1FFF >> 3);

	return s;
}

/**
 * Allocates a header of memory of (at least) `size` bytes.
 */
heap_handle heap_alloc(heap_segment_ptr s, heap_size size) {

	// Adjust given size to 8 bytes boundary (shift right with 3 bits).
	size = heap_alloc_size(size);

	// ---------------------------------------------------------
	// 1. Search for a free header in the free-list:
	//
	// Traverse the blocks list, searching for a header of
	// the appropriate size

	{
		heap_header_address header = heap_header_find(s, size);
		if (header != 0xffff) {
			return (heap_handle)header;
		}
	}

	// ---------------------------------------------------------
	// 2. If header not found in the free list, request from OS:

	// No header found, request to map more memory from the OS,
	// bumping the program break (brk).
	heap_header_address header = heap_header_add(s, size);

	// Set the size:
	heap_header_get(header)->size = size;
	heap_header_get(header)->next = 0;

	heap_header_list_insert(&s->heapList, header);

	return (heap_handle)header;
}

/**
 * Frees the previously allocated header.
 */
void heap_free(heap_segment_ptr s, heap_handle block_handle) {

	heap_header_address header = block_handle;
	{
		heap_header_address freeBlock = heap_header_can_coalesce_left(s, header);
		if (freeBlock != 0xffff) {
			header = heap_header_coalesce_left(s, freeBlock, header);
			//printf("debug after coalesce left\n");
			//heap_print('I', idleList);
			//heap_print('F', freeList);
			//heap_print('H', heapList);
		}
	}


	{
		heap_header_address freeBlock = heap_header_can_coalesce_right(s, header);
		if (freeBlock != 0xffff) {
			header = heap_header_coalesce_right(s, header, freeBlock);
			//printf("debug after coalesce right\n");
			//heap_print('I', idleList);
			//heap_print('F', freeList);
			//heap_print('H', heapList);
		}
	}

	// Remove header from heapList
	heap_header_list_remove(&s->heapList, header);

	// Attach Block to freeList
	heap_header_list_insert(&s->freeList, header);

	//printf("debug after free\n");
	//heap_print('I', idleList);
	//heap_print('F', freeList);
	//heap_print('H', heapList);
}


void heap_dump(heap_segment_ptr s) {
	heap_print('I', s->idleList);
	heap_print('F', s->freeList);
	heap_print('H', s->heapList);
}

