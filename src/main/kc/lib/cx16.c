
/**
 * @file cx16.c
 * @author Jesper Gravgaard / Sven Van de Velde
 * @brief Contains functions to control the features of the Commander X16.
 * Commander X16 Functions.  
 * https://www.commanderx16.com/forum/index.php?/about-faq/  
 * https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md  
 * @version 0.1
 * @date 2021-06-13
 * 
 * @copyright Copyright (c) 2021
 * 
 */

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
inline cx16_ptr cx16_bram_ptr_inc(char bank, char* sptr, unsigned int inc) {

    char banks = BYTE1(inc) >> 5;

    // printf("bank = %x, sptr = %p, inc = %x, banks = %x ", bank, sptr, inc, banks);
    // while(!getin());

    sptr -= 0xa000;
    unsigned int rptr = ((unsigned int)sptr + (inc & 0x1FFF));
    char diff = BYTE1(rptr) >> 5; // if the inc crosses the 0x2000 boundary, then this bit will be set.

    bank = bank + banks + diff;
    cx16_bram_bank_set(bank);

    rptr = (rptr & 0x1FFF) + 0xA000;

    // printf("bank = %x, diff = %x, rptr = %x\n", bank, diff, rptr);
    // while(!getin());

    return (cx16_ptr)rptr;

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

/**
 * @brief Create a packed banked ram pointer from an 8 bit bank and 16 bit pointer, which is compressed in a 2 byte word.  
 * The returned address is aligned to 8 bytes in bram, and holds the pointer in 64 banks.  
 * So remember the loss of precision:  
 *   - The 8 bit bank is compressed to 6 bits. The 2 upper bits of the bank are discarded.
 *   - The 13 bit pointer from A000 till C0000 is compressed to a 10 bit pointer!
 * 
 * @param bank The 8 bit bank.
 * @param ptr The 16 bit pointer in banked ram between A000 and C000.
 * @return cx16_bram_packed 
 */
inline cx16_bram_packed cx16_bram_pack(cx16_bank bank, cx16_ptr ptr) {
    return (cx16_bram_packed)bank << 10 + (cx16_bram_packed)((ptr-0xA000) >> 3);
}

/**
 * @brief Return from a packed banked ram pointer the embedded bank in an 8-bit byte.
 * 
 * @param bram_packed The packed banked ram pointer.
 * @return cx16_bank The 8 bit bank.
 */
inline cx16_bank    cx16_bram_unpack_bank(cx16_bram_packed bram_packed) {
    return (cx16_bank)BYTE1(bram_packed) >> 2;
}

/**
 * @brief Return from a packed banked ram pointer the 16 bit address, but is now aligned to 8 bytes in memory space! (due to the loss of precision).
 * 
 * @param bram_packed The packed banked ram pointer.
 * @return cx16_ptr The 16 bit pointer, pointing to a location in banked ram between A000 and C000.
 */
inline cx16_ptr     cx16_bram_unpack_ptr(cx16_bram_packed bram_packed) {
    return (cx16_ptr)((bram_packed << 3 ) & 0x1FFF ) + 0xA000;
}

/**
 * @brief Create a packed vera ram pointer from an 8 bit bank and 16 bit offset, which is compressed in a 2 byte word.  
 * The returned address is aligned to 2 bytes in vram in 2 banks.  
 * So remember the loss of precision:  
 *   - The 1 bit bank is stored in bit 16 of the packed address.
 *   - The 16 bit offset from 0x0000 till 0xFFFF is 1x shifted to the right to a 15 bit offset, aligning to 2 bytes in vram.
 * 
 * @param bank The 1 bit bank in vram. 
 * @param offset The 16 bit offset in vram.
 * @return cx16_vram_packed The packed vera ram address.
 */
inline cx16_vram_packed cx16_vram_pack(cx16_bank bank, cx16_offset offset) {
    return (cx16_vram_packed)bank << 13 + (cx16_vram_packed)(offset) >> 3;
}

/**
 * @brief Return from a packed vera ram address the embedded bank in an 8-bit byte.
 * 
 * @param vram_packed The packed vera ram address.
 * @return cx16_bank The 8 bit bank.
 */
inline cx16_bank    cx16_vram_unpack_bank(cx16_vram_packed vram_packed) {
    return (cx16_bank)BYTE1(vram_packed) >> 5;
}

/**
 * @brief Return from a packed vera ram address the 16 bit offset, but is now aligned to 2 bytes in vera ram! (due to the loss of precision).
 * 
 * @param bram_packed The packed vera ram address.
 * @return cx16_offset The 16 bit offset, pointing to a location in vera ram between 0x0000 and 0xFFFF in a bank.
 */
inline cx16_offset  cx16_vram_unpack_offset(cx16_vram_packed vram_packed) {
    return (cx16_offset)vram_packed << 3;
}


inline cx16_size_packed cx16_size_pack(cx16_size size) {
    return (cx16_size_packed)size >> 3;
}

inline cx16_size cx16_size_unpack(cx16_size_packed size_packed) {
    return (cx16_size)size_packed << 3;
}


inline dword cx16_bram_user() {
    return 0x02000; // cx16 bank 1 is the start, bank 0 is used by the cx16 roms.
}

/**
 * @brief Load a file to banked ram located between address 0xA000-0xC000 incrementing the banks.
 * 
 * @param channel 
 * @param device 
 * @param secondary 
 * @param filename 
 * @param bank 
 * @param sptr 
 * @return cx16_ptr 
 *  - 0x0000: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
 *  - other: OK! The last pointer between 0xA000 and 0xC000 is returned. Note that the last pointer is indicating the first free byte.
 */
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


/**
 * @brief Copy block of memory from ram to vram.  
 * Copies num bytes from the ram source pointer to the vram bank/offset.
 * 
 * @param dbank_vram Destination vram bank.
 * @param doffset_vram The destination vram offset, 0x0000 till 0xFFFF)
 * @param sptr_ram Source pointer in ram.
 * @param num Amount of bytes to copy.
 */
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


/**
 * @brief Copy block of memory from vram to ram.  
 * Copies num bytes from the source vram bank/offset to the ram destination pointer.
 * 
 * @param dptr Destination vram pointer.
 * @param sbank_vram Source vram bank.
 * @param soffset_vram Source vram offset.
 * @param num Amount of bytes to copy.
 */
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


/**
 * @brief Copy block of memory from vram to vram with specified vera increments/decrements.  
 * Copies num bytes from the source vram bank/offset to the destination vram bank/offset, with specified increment/decrement.
 * 
 * @param dbank_vram Destination vram bank.
 * @param doffset_vram Destination vram offset.
 * @param dinc Destination vram increment/decrement. 
 * @param sbank_vram Source vram bank.
 * @param soffset_vram Source vram offset.
 * @param sinc Source vram increment/decrement.
 * @param num Amount of bytes to copy.
 */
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


/**
 * @brief Copy block of memory from vram to vram.  
 * Copies num bytes from the source vram bank/offset to the destination vram bank/offset.
 * 
 * @param dbank_vram Destination vram bank.
 * @param doffset_vram Destination vram offset.
 * @param sbank_vram Source vram bank.
 * @param soffset_vram Source vram offset.
 * @param num Amount of bytes to copy.
 */
void cx16_cpy_vram_from_vram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned int num ) {

    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = BYTE0(soffset_vram);
    *VERA_ADDRX_M = BYTE1(soffset_vram);
    *VERA_ADDRX_H = VERA_INC_1 | sbank_vram;

    // Select DATA1
    *VERA_CTRL |= VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = VERA_INC_1 | dbank_vram;

    // Transfer the data
    for(unsigned int i=0; i<num; i++) {
        *VERA_DATA1 = *VERA_DATA0;
    }
}


/**
 * @brief Copy block of memory from bram to vram.  
 * Copies num bytes from the source bram bank/pointer to the destination vram bank/offset.
 * 
 * @param dbank_vram Destination vram bank between 0 and 1.
 * @param doffset_vram Destination vram offset between 0x0000 and 0xFFFF.
 * @param sbank_vram Source bram bank between 0 and 255 (Depending on banked ram availability, maxima can be 63, 127, 191 or 255). 
 * @param sptr_bram Source bram pointer between 0xA000 and 0xC000.
 * @param num Amount of bytes to copy.
 */
void cx16_cpy_vram_from_bram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_bank sbank_bram, cx16_ptr sptr_bram, unsigned int num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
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


/**
 * @brief Set block of memory in vram to a value.  
 * Sets num bytes to the destination vram bank/offset to the specified data value.
 * 
 * @param dbank_vram Destination vram bank between 0 and 1.
 * @param doffset_vram Destination vram offset between 0x0000 and 0xFFFF.
 * @param data The data to be set in word value.
 * @param num Amount of bytes to set.
 */
void cx16_set_vram(cx16_bank dbank_vram, cx16_offset doffset_vram, unsigned int data, unsigned int num ) {
    // Select DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    // Set address
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = VERA_INC_1 | dbank_vram;
    // Transfer the data
    for(unsigned int i = 0; i<num; i++) {
        *VERA_DATA0 = BYTE0(data);
        *VERA_DATA0 = BYTE1(data);
    }
}


