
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
#include <cx16-veralib.h>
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
inline cx16_bram_ptr cx16_bram_ptr_inc(char bank, char* sptr, unsigned int inc) {

    char banks = BYTE1(inc) >> 5;

    // printf("bank = %x, sptr = %p, inc = %x, banks = %x ", bank, sptr, inc, banks);
    // while(!getin());

    sptr -=  0xA000;
    unsigned int rptr = ((unsigned int)sptr + (inc & 0x1FFF));
    char diff = BYTE1(rptr) >> 5; // if the inc crosses the 0x2000 boundary, then this bit will be set.

    bank = bank + banks + diff;
    cx16_bram_bank_set(bank);

    rptr = (rptr & 0x1FFF) + 0xA000;

    // printf("bank = %x, diff = %x, rptr = %x\n", bank, diff, rptr);
    // while(!getin());

    return (cx16_bram_ptr)rptr;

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


inline dword cx16_bram_user() {
    return 0x02000; // cx16 bank 1 is the start, bank 0 is used by the cx16 roms.
}

/**
 * @brief Load a file to banked ram located between address 0xA000 and 0xBFFF incrementing the banks.
 *
 * @param channel
 * @param device
 * @param secondary
 * @param filename
 * @param bank
 * @param sptr
 * @return cx16_bram_ptr
 *  - 0x0000: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
 *  - other: OK! The last pointer between 0xA000 and 0xBFFF is returned. Note that the last pointer is indicating the first free byte.
 */
unsigned int cx16_bram_load(char channel, char device, char secondary, char* filename, cx16_bank bank, cx16_bram_ptr sptr) {
    byte status = 0;
    char ch = 0;
    unsigned int size = 0;

    byte bank_old = cx16_bram_bank_set(bank);

    cbm_k_setnam(filename);
    cbm_k_setlfs(channel, device, secondary);

    status = cbm_k_open();
    if(status!=$FF) return 0;

    status = cbm_k_chkin(channel);
    if(status!=$FF) return 0;

    ch = cbm_k_chrin();
    status = cbm_k_readst();

    size++;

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
        size++;
        ch = cbm_k_chrin();
        status = cbm_k_readst();
    }
    status = cbm_k_close(channel);
    cbm_k_clrchn();
    // printf("\n");

    cx16_bram_bank_set(bank_old);
    if(status==0xFF)
        return size;
    else
        return 0;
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
    *VERA_ADDRX_L = BYTE0(vaddr);
    *VERA_ADDRX_M = BYTE1(vaddr);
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
    *VERA_ADDRX_L = BYTE0(vaddr);
    *VERA_ADDRX_M = BYTE1(vaddr);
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
void cx16_cpy_vram_from_ram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_ram_ptr sptr_ram, unsigned int num ) {

    vera_vram_data0_bank_offset(dbank_vram, doffset_vram, vera_inc_1);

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
void cx16_cpy_ram_from_vram(cx16_ram_ptr dptr, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned int num ) {

    vera_vram_data0_bank_offset(sbank_vram,soffset_vram,vera_inc_1);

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
void cx16_cpy_vram_from_vram_inc(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, unsigned char dinc, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned char sinc, unsigned int num ) {

    vera_vram_data0_bank_offset(sbank_vram,soffset_vram,sinc);
    vera_vram_data1_bank_offset(dbank_vram,doffset_vram,dinc);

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
void cx16_cpy_vram_from_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned int num ) {

    vera_vram_data0_bank_offset(sbank_vram, soffset_vram, vera_inc_1);
    vera_vram_data1_bank_offset(dbank_vram, doffset_vram, vera_inc_1);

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
 * @param sptr_bram Source bram pointer between 0xA000 and 0xBFFF.
 * @param num Amount of bytes to copy.
 */
void cx16_cpy_vram_from_bram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_bram, cx16_bram_ptr sptr_bram, unsigned int num ) {

    vera_vram_data0_bank_offset(dbank_vram, doffset_vram, vera_inc_1);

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
 * @brief Copy a block of memory in VRAM from a source to a target destination.
 * This function is designed to copy maximum 255 bytes of memory in one step.
 * If more than 255 bytes need to be copied, use the cx16_cpy16_vram_from_vram function.
 * 
 * @see cx16_cpy16_vram_from_vram
 * 
 * @param dbank_vram Bank of the destination location in vram.
 * @param doffset_vram Offset of the destination location in vram.
 * @param sbank_vram Bank of the source location in vram.
 * @param soffset_vram Offset of the source location in vram.
 * @param num16 Specified the amount of bytes to be copied.
 */
void cx16_cpy8_vram_from_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned char num8) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(soffset_vram);
    *VERA_ADDRX_M = BYTE1(soffset_vram);
    *VERA_ADDRX_H = sbank_vram | VERA_INC_1;

    *VERA_CTRL |= VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = dbank_vram | VERA_INC_1;

    // the size is only a byte, this is the fastest loop!
    while(num8--) {
        *VERA_DATA1 = *VERA_DATA0;
    }
}

/**
 * @brief Copy a block of memory in VRAM from a source to a target destination.
 * This function is designed to copy more than 255 bytes of memory in one step.
 * If less than 255 bytes need to be copied, use the cx16_cpy8_vram_from_vram function.
 * 
 * @see cx16_cpy8_vram_from_vram
 * 
 * @param dbank_vram Bank of the destination location in vram.
 * @param doffset_vram Offset of the destination location in vram.
 * @param sbank_vram Bank of the source location in vram.
 * @param soffset_vram Offset of the source location in vram.
 * @param num16 Specified the amount of bytes to be copied.
 */
void cx16_cpy16_vram_from_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned int num16) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(soffset_vram);
    *VERA_ADDRX_M = BYTE1(soffset_vram);
    *VERA_ADDRX_H = sbank_vram | VERA_INC_1;

    *VERA_CTRL |= VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = dbank_vram | VERA_INC_1;

    // the size is a word.
    while(num16--) {
        *VERA_DATA1 = *VERA_DATA0;
    }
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
void cx16_set_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, word data, word num ) {

    vera_vram_data0_bank_offset(dbank_vram, doffset_vram, vera_inc_1);

    // Transfer the data
    for(word i = 0; i<num; i++) {
        *VERA_DATA0 = BYTE0(data);
        *VERA_DATA0 = BYTE1(data);
    }
}


