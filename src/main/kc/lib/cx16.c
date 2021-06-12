// Commander X16 Functions
// https://www.commanderx16.com/forum/index.php?/about-faq/
// https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md

#include <cx16.h>
#include <kernal.h>

// Configure the bank of a banked ram on the X16.
inline unsigned char  cx16_bram_bank_set(unsigned char bank) {
    char current_bank = VIA1->PORT_A;
    VIA1->PORT_A = bank;
    return current_bank;
}

// Get the current bank of a banked ram on the X16.
inline unsigned char  cx16_bram_bank_get() {
    return VIA1->PORT_A;
}

// Increase a cx16 banked pointer, so that the bank setting evolves with the increment.
inline unsigned char* cx16_bram_ptr_inc(char bank, char* sptr, unsigned int inc) {

    char banks = (>inc) >> 5;

    // printf("bank = %x, sptr = %p, inc = %x, banks = %x ", bank, sptr, inc, banks);
    // while(!getin());

    sptr -= 0xa000;
    unsigned int rptr = ((unsigned int)sptr + (inc & 0x1FFF));
    char diff = (>rptr) >> 5; // if the inc crosses the 0x2000 boundary, then this bit will be set.

    bank = bank + banks + diff;
    cx16_bram_bank_set(bank);

    rptr = (rptr & 0x1FFF) + 0xA000;

    // printf("bank = %x, diff = %x, rptr = %x\n", bank, diff, rptr);
    // while(!getin());

    return (unsigned char*)rptr;

}

// Configure the bank of a banked rom on the X16.
char cx16_brom_bank_set(char bank) {
    char current_bank = VIA1->PORT_B;
    VIA1->PORT_B = bank;
    return current_bank;
}

// Get the current bank of a banked rom on the X16.
char cx16_brom_bank_get() {
    return VIA1->PORT_B;
}

inline cx16_bram_address cx16_bram_pack_address(cx16_bank bank, cx16_ptr ptr) {
    return (cx16_bram_address)bank << 10 + (cx16_bram_address)((ptr-0xA000) >> 3);
}

inline cx16_bank    cx16_bram_unpack_bank(cx16_bram_address address) {
    return (cx16_bank)>address >> 2;
}

inline cx16_ptr     cx16_bram_unpack_ptr(cx16_bram_address address) {
    return (cx16_ptr)((address << 3 ) & 0x1FFF ) + 0xA000;
}

inline cx16_vram_address cx16_vram_pack_address(cx16_bank bank, cx16_offset offset) {
    return (cx16_vram_address)bank << 13 + (cx16_vram_address)(offset) >> 3;
}

inline cx16_bank    cx16_vram_unpack_bank(cx16_vram_address address) {
    return (cx16_bank)>address >> 5;
}

inline cx16_offset  cx16_vram_unpack_offset(cx16_vram_address address) {
    return (cx16_offset)address << 3;
}


inline cx16_size_packed cx16_size_pack(cx16_size_unpacked size) {
    return (cx16_size_packed)size >> 3;
}

inline cx16_size_unpacked cx16_size_unpack(cx16_size_packed size) {
    return (cx16_size_unpacked)size << 3;
}


inline dword cx16_bram_user() {
    return 0x02000; // cx16 bank 1 is the start, bank 0 is used by the cx16 roms.
}

// Load a file to cx16 banked RAM at address A000-BFFF.
// Returns a status:
// - 0xff: Success
// - other: Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
cx16_ptr cx16_load_ram_banked(char channel, char device, char secondary, char* filename, cx16_bank bank, cx16_ptr sptr) {
    byte status = 0;
    char ch = 0;

    byte bank_old = cx16_bram_bank_set(bank);

    cbm_k_setnam(filename);
    cbm_k_setlfs(channel, device, secondary);

    status = cbm_k_open();
    if(status!=$FF) return (cx16_ptr)0;

    status = cbm_k_chkin(channel);
    if(status!=$FF) return (cx16_ptr)0;

    ch = cbm_k_chrin();
    status = cbm_k_readst();

    byte* ptr = sptr;
    // gotoxy(0,10);
    // printf("load: ptr = %p, bank = %x", ptr, bank);
    while (!status) {
        if(ptr == 0xC000) {
            bank++;
            // printf(", %x", (word)bank);
            cx16_bram_bank_set(bank); // select the bank
            ptr = (byte*)0xA000;
        }
        *ptr = ch;
        // gotoxy(0,10);
        // printf("load: ptr = %p, bank = %x", ptr, bank);
        ptr++;
        ch = cbm_k_chrin();
        status = cbm_k_readst();
    }
    status = cbm_k_close(channel);
    cbm_k_clrchn();
    // printf("\n");

    cx16_bram_bank_set(bank_old);
    if(status==0xFF)
        return ptr;
    else
        return (cx16_ptr)0x0000;
}

// Put a single byte into VRAM.
// Uses VERA DATA0
// - bank: Which 64K VRAM bank to put data into (0/1)
// - addr: The address in VRAM
// - data: The data to put into VRAM
void vpoke(char vbank, char* vaddr, char data) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <vaddr;
    *VERA_ADDRX_M = >vaddr;
    *VERA_ADDRX_H = VERA_INC_0 | vbank;
    // Set data
    *VERA_DATA0 = data;
}

// Read a single byte from VRAM.
// Uses VERA DATA0
// - bank: Which 64K VRAM bank to put data into (0/1)
// - addr: The address in VRAM
// - returns: The data to put into VRAM
char vpeek(char vbank, char* vaddr) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <vaddr;
    *VERA_ADDRX_M = >vaddr;
    *VERA_ADDRX_H = VERA_INC_0 | vbank;
    // Get data
    return *VERA_DATA0;
}

// Copy block of memory (from RAM to VRAM)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination in VRAM.
// - dbank_vram: Which 64K VRAM bank to put data into (0/1)
// - doffset_vram: The destination pointer in VERA VRAM (0x0000 till 0xffff)
// - sptr_ram: The source address in cx16 main RAM (cx16 banked ram can be included if bank is properly set).
// - num: The number of bytes to copy
void cx16_cpy_vram_from_ram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_ram_ptr sptr_ram, unsigned int num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <doffset_vram;
    *VERA_ADDRX_M = >doffset_vram;
    *VERA_ADDRX_H = VERA_INC_1 | dbank_vram;
    // Transfer the data
    unsigned char *end = (unsigned char*)sptr_ram+num;
    for(char *s = sptr_ram; s!=end; s++)
        *VERA_DATA0 = *s;
}

// Copies block of memory from VRAM to RAM
// - dptr: The destination address in RAM
// - sbank_vram: Which 64K VRAM bank to get data from (0/1)
// - soffset_vram: The source address in VRAM
// - num: The number of bytes to copy
void cx16_cpy_ram_from_vram(cx16_ram_ptr dptr, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned int num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <soffset_vram;
    *VERA_ADDRX_M = >soffset_vram;
    *VERA_ADDRX_H = VERA_INC_1 | sbank_vram;
    // Get the data
    unsigned char *end = (unsigned char*)dptr+num;
    for(unsigned char *s = dptr; s!=end; s++)
        *s = *VERA_DATA0;
}

// Copy block of memory (from VRAM to VRAM)
// Copies the values from the location pointed by src to the location pointed by dest.
// The method uses the VERA access ports 0 and 1 to copy data from and to in VRAM.
// - dbank_vram:  64K VRAM bank number to copy to (0/1).
// - doffset_vram: pointer to the location to copy to. Note that the address is a 16 bit value!
// - dinc: the increment indicator, VERA needs this because addressing increment is automated by VERA at each access.
// - sbank_vram:  64K VRAM bank number to copy from (0/1).
// - soffset_vram: pointer to the location to copy from. Note that the address is a 16 bit value!
// - sinc: the increment indicator, VERA needs this because addressing increment is automated by VERA at each access.
// - num: The number of bytes to copy
void cx16_cpy_vram_from_vram_inc(cx16_bank dbank_vram, cx16_offset doffset_vram, unsigned char dinc, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned char sinc, unsigned int num ) {

    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <soffset_vram;
    *VERA_ADDRX_M = >soffset_vram;
    *VERA_ADDRX_H = sinc | sbank_vram;

    // Select DATA1
    *VERA_CTRL |= VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <doffset_vram;
    *VERA_ADDRX_M = >doffset_vram;
    *VERA_ADDRX_H = dinc | dbank_vram;

    // Transfer the data
    for(unsigned int i=0; i<num; i++) {
        *VERA_DATA1 = *VERA_DATA0;
    }
}

// Copy block of memory (from VRAM to VRAM)
// Copies the values from the location pointed by src to the location pointed by dest.
// The method uses the VERA access ports 0 and 1 to copy data from and to in VRAM.
// - dbank_vram:  64K VRAM bank number to copy to (0/1).
// - doffset_vram: offset to the location to copy to. Note that the address is a 16 bit value!
// - sbank_vram:  64K VRAM bank number to copy from (0/1).
// - sptr_vram: offset to the location to copy from. Note that the address is a 16 bit value!
// - num: The number of bytes to copy
void cx16_cpy_vram_from_vram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned int num ) {

    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <soffset_vram;
    *VERA_ADDRX_M = >soffset_vram;
    *VERA_ADDRX_H = VERA_INC_1 | sbank_vram;

    // Select DATA1
    *VERA_CTRL |= VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <doffset_vram;
    *VERA_ADDRX_M = >doffset_vram;
    *VERA_ADDRX_H = VERA_INC_1 | dbank_vram;

    // Transfer the data
    for(unsigned int i=0; i<num; i++) {
        *VERA_DATA1 = *VERA_DATA0;
    }
}

// Copy block of cx16 banked ram (256 banks at A000-BFFF) to vera vram.
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination in VRAM.
// - dbank_vram:  64K VRAM bank number to copy to (0/1).
// - doffset_vram: pointer to the location to copy to. Note that the address is a 16 bit value!
// - sptr_bram: pointer in the 0xA000 to 0xBFFF address space. The cx16 bank must be set before this routine call.
// - num: word of the number of bytes to copy.
// Note: This function can switch RAM bank during copying to copy data from multiple RAM banks, but the bank is reset after copying.
void cx16_cpy_vram_from_bram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_bank sbank_bram, cx16_ptr sptr_bram, unsigned int num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <doffset_vram;
    *VERA_ADDRX_M = >doffset_vram;
    *VERA_ADDRX_H = dbank_vram | VERA_INC_1;

    byte bank = cx16_bram_bank_set(sbank_bram);

    byte* ptr = (byte*)sptr_bram;
    for(unsigned int i=0; i<num; i++) {
        if(ptr == 0xC000) {
            bank++;
            cx16_bram_bank_set(bank); // select the bank
            ptr = (byte*)0xA000;
        }
        *VERA_DATA0 = *ptr;
        ptr++;
    }

    cx16_bram_bank_set(bank);
}

// Set block of memory in VRAM to a word value .
// Sets num words  to a value to the memory block pointed to by destination in VRAM.
// - dbank_vram: Which 64K VRAM bank to put data into (0/1)
// - doffset_vram: The destination address in VRAM
// - data: The unsigned int value to initialize the vram.
// - num: The number of bytes to set.
void cx16_set_vram(cx16_bank dbank_vram, cx16_offset doffset_vram, unsigned int data, unsigned int num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = <doffset_vram;
    *VERA_ADDRX_M = >doffset_vram;
    *VERA_ADDRX_H = VERA_INC_1 | dbank_vram;
    // Transfer the data
    for(unsigned int i = 0; i<num; i++) {
        *VERA_DATA0 = <data;
        *VERA_DATA0 = >data;
    }
}


