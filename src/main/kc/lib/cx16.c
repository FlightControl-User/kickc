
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
#include <stdlib.h>
#include <cx16-vera.h>



// Initializer for X16 Commander interrupt vector
#pragma constructor_for(cx16_init, cx16_kernal_irq)

__mem __export word isr_vsync = 0x0314;

void cx16_init() {
    isr_vsync = *(word*)0x0314;
}

void cx16_kernal_irq(IRQ_TYPE irq) {
    *KERNEL_IRQ = irq;
}


/**
 * @brief Push the old bank on the stack and set the active bank of banked ram on the X16.
 * Banked ram is the memory location between 0xA000 and 0xBFFF.
 * 
 * @param bank Switch to this bank.
 */
inline void bank_push_set_bram(bram_bank_t bank)
{
    asm {
        lda $00
        pha
    }
    BRAM = bank;
}

/**
 * @brief Set the active bank of banked ram on the X16.
 * Banked ram is the memory location between 0xA000 and 0xBFFF.
 * 
 * @param bank Switch to this bank.
 */
inline void bank_set_bram(bram_bank_t bank)
{
    BRAM = bank;
}

/**
 * @brief Set the active bank of banked ram on the X16.
 * Banked ram is the memory location between 0xA000 and 0xBFFF.
 * The old bank is pushed on the stack, and must be retrieved with bank_pop_bram!!!
 * 
 * @param bank Switch to this bank.
 */
inline void bank_push_bram()
{
    asm {
        lda $00
        pha
    }
}

/**
 * @brief Get the active bank of banked ram on the X16.
 * Banked ram is the memory location between 0xA000 and 0xBFFF.
 * 
 * @return unsigned char The current active bank.
 */
inline unsigned char  bank_get_bram()
{
    return BRAM;
} 

/**
 * @brief Get the old bank of banked ram on the X16 from the stack.
 * Banked ram is the memory location between 0xA000 and 0xBFFF.
 * The old bank was set with bank_push_bram()!!!
 */
inline void bank_pull_bram()
{
    asm {
        pla
        sta $00
    }
}

/**
 * @brief Set the active banked rom on the X16.
 * 
 * There are several banked roms available between 0xC000 and 0xFFFF.
 * 
 * Bank	Name	Description
 * 0	KERNAL	character sets (uploaded into VRAM), MONITOR, KERNAL
 * 1	KEYBD	Keyboard layout tables
 * 2	CBDOS	The computer-based CBM-DOS for FAT32 SD cards
 * 3	GEOS	GEOS KERNAL
 * 4	BASIC	BASIC interpreter
 * 5	MONITOR	Machine Language Monitor
 * 
 * Detailed documentation in the CX16 programmers reference:
 * https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md
 * 
 * Note: This method will change when R39 is released, 
 * as the bank is modified using zero page 0x01, instead of the VIA.
 * 
 * @param bank Switch to this bank.
 */
inline void bank_set_brom(brom_bank_t bank) {
    #ifdef X16_R38
    VIA1->PORT_B = bank;
    #else
    BROM = bank;
    #endif
}

/**
 * @brief Get the active banked rom on the X16.
 * There are several banked roms available between 0xC000 and 0xFFFF.
 * 
 * Bank	Name	Description
 * 0	KERNAL	character sets (uploaded into VRAM), MONITOR, KERNAL
 * 1	KEYBD	Keyboard layout tables
 * 2	CBDOS	The computer-based CBM-DOS for FAT32 SD cards
 * 3	GEOS	GEOS KERNAL
 * 4	BASIC	BASIC interpreter
 * 5	MONITOR	Machine Language Monitor
 * 
 * Detailed documentation in the CX16 programmers reference:
 * https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md
 * 
 * Note: This method will change when R39 is released, 
 * as the bank is modified using zero page 0x01, instead of the VIA.
 * 
 * @return unsigned char The current active bank.
 */
brom_bank_t bank_get_brom() {
    #ifdef X16_R38
    return VIA1->PORT_B;
    #else
    return BROM;
    #endif
}


// Increase a cx16 banked pointer, so that the bank setting evolves with the increment.
/**
 * @brief Increase a banked pointer, located between 0xA000 and 0xBFFF,
 * so that the bank setting evolves with the increment, increasing the bank and restaring at 0xA000
 * once the 0xBFFF boundary has been reached.
 * 
 * @param bank Bank on which the pointer is mapped.
 * @param sptr The pointer to increment.
 * @param inc The increment.
 * @return bram_ptr_t The new calculated pointer.
 */
bram_ptr_t bank_bram_ptr_inc(char bank, char* sptr, unsigned int inc) {

    char banks = BYTE1(inc) >> 5; // This returns the number of banks the increment will cover. 

    sptr -=  0xA000;
    unsigned int rptr = ((unsigned int)sptr + (inc & 0x1FFF));
    char diff = BYTE1(rptr) >> 5; // if the inc crosses the 0x2000 boundary, then this bit will be set.

    bank = bank + banks + diff;
    bank_set_bram(bank);

    rptr = (rptr & 0x1FFF) + 0xA000;

    return (bram_ptr_t)rptr;

}

/**
 * @brief Load a file to banked ram located between address 0xA000 and 0xBFFF incrementing the banks.
 *
 * @param channel Input channel.
 * @param device Input device.
 * @param secondary Secondary channel.
 * @param filename Name of the file to be loaded.
 * @return 
 *  - 0x0000: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
 *  - other: OK! The last pointer between 0xA000 and 0xBFFF is returned. Note that the last pointer is indicating the first free byte.
 */
unsigned char file_open(char channel, char device, char secondary, char* filename)
{
    unsigned char status = 0;

    #ifdef __DEBUG_FILE
        printf("open file, c=%u, d=%u, s=%u, f=%s", channel, device, secondary, filename);
    #endif

    cbm_k_setnam(filename);
    cbm_k_setlfs(channel, device, secondary);

    status = cbm_k_open();

    #ifdef __DEBUG_FILE
        printf(", open status=%u", status);
    #endif

    status = cbm_k_readst();
    #ifdef __DEBUG_FILE
        printf(", open status=%u", status);
    #endif
    if(status) return status;

    status = cbm_k_chkin(channel);
    status = cbm_k_readst();

    #ifdef __DEBUG_FILE
        printf(", chkin status=%u\n", status);
    #endif

    #ifdef __DEBUG_FILE
        // cbm_k_chkin(0);
        // while(!getin());
    #endif

    return status;
}

// /**
//  * @brief Load a file to banked ram located between address 0xA000 and 0xBFFF incrementing the banks.
//  *
//  * @param channel Input channel.
//  * @param device Input device.
//  * @param secondary Secondary channel.
//  * @param filename Name of the file to be loaded.
//  * @param bank The bank in banked ram to where the data of the file needs to be loaded.
//  * @param sptr The pointer between 0xA000 and 0xBFFF in banked ram.
//  * @return bram_ptr_t
//  *  - 0x0000: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
//  *  - other: OK! The last pointer between 0xA000 and 0xBFFF is returned. Note that the last pointer is indicating the first free byte.
//  */
// unsigned char file_load_size(char channel, char device, char secondary, bram_bank_t dbank, bram_ptr_t dptr, size_t size) 
// {
//     #ifdef __DEBUG_FILE
//         printf("load file, c=%u, d=%u, s=%u, b=%x, p=%p, si=%u", channel, device, secondary, dbank, dptr, size);
//     #endif

//     unsigned char status = 0;
//     char ch = 0;
//     unsigned int read = 0;

//     byte bank_old = bank_get_bram();
//     bank_set_bram(dbank);

//     status = cbm_k_chkin(channel);
//     status = cbm_k_readst();
//     if(status) return 0;

//     byte* ptr = dptr;

//     // gotoxy(0,10);
//     // printf("load: ptr = %p, bank = %x", ptr, bank);
//     while ((size && read < size) || !size) {

//         ch = cbm_k_chrin();

//         // OK, character read and not end of input
//         read++;

//         // check if pointer is between bram boundaries
//         if(ptr == 0xC000) {
//             dbank++;
//             // printf(", %x", (word)bank);
//             bank_set_bram(dbank); // select the bank
//             ptr = (byte*)0xA000;
//         }

//         // put the read character into the pointer location
//         *ptr = ch;

//         // increase the pointer
//         ptr++;

//         status = cbm_k_readst();
//         if(status) break;
//     }

//     #ifdef __DEBUG_FILE
//         printf(", r=%u, status=%u\n", read, status);
//     #endif

//     bank_set_bram(bank_old);

//     #ifdef __DEBUG_FILE
//         // cbm_k_chkin(0);
//         // while(!getin());
//     #endif

//     return 0;
// }

/**
 * @brief Load a file to ram or (banked ram located between address 0xA000 and 0xBFFF), incrementing the banks.
 * This function uses the new CX16 macptr kernal API at address $FF44.
 *
 * @param channel Input channel.
 * @param device Input device.
 * @param secondary Secondary channel.
 * @param filename Name of the file to be loaded.
 * @param bank The bank in banked ram to where the data of the file needs to be loaded.
 * @param sptr The pointer between 0xA000 and 0xBFFF in banked ram.
 * @return char status
 *  - not 0: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
 *  - 0: OK!
 */
unsigned int file_load_size(char channel, char device, char secondary, bram_bank_t dbank, bram_ptr_t dptr, size_t size) 
{
    #ifdef __DEBUG_FILE
        printf("load file, c=%u, d=%u, s=%u, b=%x, p=%p, si=%u", channel, device, secondary, dbank, dptr, size);
    #endif

    unsigned int status = 0;

    unsigned int read = 0;
    unsigned int remaining = size;

    byte bank_old = bank_get_bram();
    bank_set_bram(dbank);

    status = cbm_k_chkin(channel);
    status = cbm_k_readst();
    #ifdef __DEBUG_FILE
        printf(", chkin status=%u", status);
    #endif
    if(status) return 0;

    char* ptr = dptr;
    if(BYTE1(ptr) == 0xC0) ptr -= 0x2000;

    unsigned int bytes = 0;
    do {
        if(!size) {
            #ifdef __DEBUG_FILE
                printf(", reading max ptr=%p", ptr);
            #endif
            bytes = cbm_k_macptr(0, ptr);
        } else {
            if(remaining >= 128) {
                #ifdef __DEBUG_FILE
                    printf(", reading 128 ptr=%p", ptr);
                #endif
                bytes = cbm_k_macptr(128, ptr);
            } else {
                #ifdef __DEBUG_FILE
                    printf(", reading remaining=%u ptr=%p", remaining, ptr);
                #endif
                bytes = cbm_k_macptr(remaining, ptr);
            }
        }

        status = cbm_k_readst();
        #ifdef __DEBUG_FILE
        printf(", macptr status=%u", status);
        #endif
        if(status & 0xBF) {
            #ifdef __DEBUG_FILE
            printf("macptr error status=%u", status);
            #endif
            return 0;
        }

        if(bytes == 0xFFFF) {
            #ifdef __DEBUG_FILE
            printf("read error!!!");
            #endif
            cbm_k_chkin(0);
            while(!getin());
            cbm_k_chkin(channel);
            return 0;
        }

        #ifdef __DEBUG_FILE
            printf(", bytes=%u", bytes);
        #endif

        read += bytes;
        ptr += bytes;
        if(BYTE1(ptr) == 0xC0) ptr -= 0x2000;
        remaining -= bytes;

        #ifdef __DEBUG_FILE
            printf(", size=%u, remaining=%u, read=%u", size, remaining, read);
        #endif


    } while ((status == 0) && ((size && remaining) || !size));

    #ifdef __DEBUG_FILE
        printf(", read bytes r=%u, status=%u\n", read, status);
    #endif

    bank_set_bram(bank_old);

    cbm_k_chkin(0);

    #ifdef __DEBUG_FILE
        while(!getin());
    #endif

    return read;
}

/**
 * @brief Load a file to banked ram located between address 0xA000 and 0xBFFF incrementing the banks.
 *
 * @param channel Input channel.
 * @param device Input device.
 * @param secondary Secondary channel.
 * @return 
 *  - 0x0000: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
 *  - other: OK! The last pointer between 0xA000 and 0xBFFF is returned. Note that the last pointer is indicating the first free byte.
 */
unsigned char file_close(char channel) 
{
    byte status = 0;

    #ifdef __DEBUG_FILE
        printf("close file, c=%u", channel);
    #endif

    status = cbm_k_close(channel);
    cbm_k_clrchn();

    #ifdef __DEBUG_FILE
        printf(", status=%u\n", status);
    #endif

    #ifdef __DEBUG_FILE
        // cbm_k_chkin(0);
        // while(!getin());
    #endif

    return status;
}

/**
 * @brief Load a file to banked ram located between address 0xA000 and 0xBFFF incrementing the banks.
 *
 * @param channel Input channel.
 * @param device Input device.
 * @param secondary Secondary channel.
 * @param filename Name of the file to be loaded.
 * @param bank The bank in banked ram to where the data of the file needs to be loaded.
 * @param sptr The pointer between 0xA000 and 0xBFFF in banked ram.
 * @return bram_ptr_t
 *  - 0x0000: Something is wrong! Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
 *  - other: OK! The last pointer between 0xA000 and 0xBFFF is returned. Note that the last pointer is indicating the first free byte.
 */
unsigned int file_load_bram(char channel, char device, char secondary, char* filename, bram_bank_t dbank, bram_ptr_t dptr) 
{

    unsigned int read = 0;
    unsigned char status = file_open(channel, device, secondary, filename);
    if (!status) {
        read = file_load_size(channel, device, secondary, dbank, dptr, 0);
        if (read)
            status = file_close(channel);
    }

    return read;
}

/**
 * @brief Put a single byte into VRAM.
 * Uses VERA DATA0.
 * 
 * @param vbank Which 64K VRAM bank to put data into (0/1).
 * @param vaddr The address in VRAM.
 * @param data The data to put into VRAM.
 */
void vpoke(vram_bank_t vbank, char* vaddr, char data) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(vaddr);
    *VERA_ADDRX_M = BYTE1(vaddr);
    *VERA_ADDRX_H = VERA_INC_0 | vbank;

    *VERA_DATA0 = data;
}


/**
 * @brief Read a single byte from VRAM.
 * Uses VERA DATA0.
 * 
 * @param vbank Which 64K VRAM bank to put data into (0/1).
 * @param vaddr The address in VRAM.
 * @return char The data to put into VRAM.
 */
char vpeek(vram_bank_t vbank, char* vaddr) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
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
void memcpy_vram_ram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, ram_ptr_t sptr_ram, unsigned int num ) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = dbank_vram | VERA_INC_1;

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
void memcpy_ram_vram(ram_ptr_t dptr, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned int num ) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(soffset_vram);
    *VERA_ADDRX_M = BYTE1(soffset_vram);
    *VERA_ADDRX_H = sbank_vram | VERA_INC_1;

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
void memcpy_vram_vram_inc(vram_bank_t dbank_vram, vram_offset_t doffset_vram, unsigned char dinc, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned char sinc, unsigned int num ) {

    // DATA0
    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(soffset_vram);
    *VERA_ADDRX_M = BYTE1(soffset_vram);
    *VERA_ADDRX_H = sbank_vram | sinc;

    // DATA1
    *VERA_CTRL |= VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = dbank_vram | dinc;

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
void memcpy_vram_bram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, bram_bank_t sbank_bram, bram_ptr_t sptr_bram, unsigned int num) {

    // DATA0
    byte bank = bank_get_bram();
    bank_set_bram(sbank_bram);

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = dbank_vram | VERA_INC_1;

    // byte* ptr = (byte*)sptr_bram;
    // for(unsigned int i=0; i<num; i++) {
    //     if(ptr == 0xC000) {
    //         sbank_bram++;
    //         bank_set_bram(sbank_bram); // select the bank
    //         ptr = (byte*)0xA000;
    //     }
    //     *VERA_DATA0 = *ptr;
    //     ptr++;
    // }

    const bram_ptr_t pagesize = (bram_ptr_t)0x100;
    const bram_ptr_t pagemask = (bram_ptr_t)0xFF00;

    // Set the page boundary.
    bram_ptr_t ptr = (bram_ptr_t)((unsigned int)sptr_bram & (unsigned int)pagemask);
    unsigned char pos = BYTE0(sptr_bram);
    unsigned char len = -BYTE0(sptr_bram);

    if(num <= (unsigned int)len)
        len = BYTE0(num);
    if(len) {
        asm {
            ldy pos
            ldx len
            lda ptr
            sta !ptr+ +1
            lda ptr+1
            sta !ptr+ +2
            !ptr: lda $ffff,y
            sta VERA_DATA0
            iny
            dex
            bne !ptr-
        }
        // do {
        //     // *VERA_DATA0 = ptr[y];
        //     asm {
        //         !ptr: lda $ffff,y
        //         sta VERA_DATA0
        //     }
        //     y++;
        //     // ptr++;
        // } while(y<x);
        ptr += 0x100;
        num -= len;
    }

    // Adjust the ptr and check if we are at page boundary.
    if(BYTE1(ptr)==0xC0) {
        ptr = (unsigned char*)0xA000;
        bank_set_bram(++sbank_bram); // select the bank
    }

    // Copy the paged part for long lasting copies.
    if(BYTE1(num)) {
        do {
            // register unsigned char y = 0;
            asm {
                ldy #0
                lda ptr
                sta !ptr+ +1
                lda ptr+1
                sta !ptr+ +2
                !:
                !ptr: lda $ffff,y
                sta VERA_DATA0
                iny
                bne !-
            }
            // do {
            //     // *VERA_DATA0 = ptr[y];
            //     asm {
            //         !ptr: lda $ffff,y
            //         sta VERA_DATA0
            //     }
            //     y++;
            //     // ptr++;
            // } while(y);
            ptr += 0x100;
            if(BYTE1(ptr)==0xC0){
                ptr = (unsigned char*)0xA000;
                bank_set_bram(++sbank_bram); // select the bank
            }
            num -= 256;
        } while(BYTE1(num));
    }

    // Now copy the remainder part.
    if(num) {
        asm {
            ldy #0
            ldx num
            lda ptr
            sta !ptr+ +1
            lda ptr+1
            sta !ptr+ +2
            !ptr: lda $ffff,y
            sta VERA_DATA0
            iny
            dex
            bne !ptr-
        }
        // do {
        //     // *VERA_DATA0 = ptr[y];
        //     asm {
        //         !ptr: lda $ffff,y
        //         sta VERA_DATA0
        //     }
        //     y++;
        // } while(y<x);
    }

    bank_set_bram(bank);
}

/**
 * @brief Copy a block of memory in VRAM from a source to a target destination.
 * This function is designed to copy maximum 255 bytes of memory in one step.
 * If more than 255 bytes need to be copied, use the memcpy_vram_vram function.
 * 
 * @see memcpy_vram_vram
 * 
 * @param dbank_vram Bank of the destination location in vram.
 * @param doffset_vram Offset of the destination location in vram.
 * @param sbank_vram Bank of the source location in vram.
 * @param soffset_vram Offset of the source location in vram.
 * @param num16 Specified the amount of bytes to be copied.
 */
void memcpy8_vram_vram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned char num8) {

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
 * If less than 255 bytes need to be copied, use the memcpy8_vram_vram function.
 * 
 * @see memcpy8_vram_vram
 * 
 * @param dbank_vram Bank of the destination location in vram.
 * @param doffset_vram Offset of the destination location in vram.
 * @param sbank_vram Bank of the source location in vram.
 * @param soffset_vram Offset of the source location in vram.
 * @param num16 Specified the amount of bytes to be copied.
 */
void memcpy_vram_vram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned int num16) {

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
 * @param data The data to be set in char value.
 * @param num Amount of bytes to set.
 */
void memset_vram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, unsigned char data, unsigned int num) {

    *VERA_CTRL &= ~VERA_ADDRSEL;
    *VERA_ADDRX_L = BYTE0(doffset_vram);
    *VERA_ADDRX_M = BYTE1(doffset_vram);
    *VERA_ADDRX_H = dbank_vram | VERA_INC_1;

    // Transfer the data
    for(word i = 0; i<num; i++) {
        *VERA_DATA0 = data;
    }
}
