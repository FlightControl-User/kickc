/**
 * @file cx16-kernal.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief 
 * Please refer to http://sta.c64.org/cbm64krnfunc.html for the list of standard CBM C64 kernal functions.
 * Please refer to https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md for the detailed list
 * of APIs backward compatible with the C64.

 * @version 0.1
 * @date 2022-01-29
 * 
 * @copyright Copyright (c) 2022
 * 
 */

#include <cx16.h>
#include <kernal.h>
#include <string.h>

/**
 * @brief Sets the logical file channel.
 * 
 * @param channel the logical file number.
 * @param device the device number.
 * @param command the command.
 */
void cbm_k_setlfs(char channel, char device, char command) 
{
    asm {
        ldx device
        lda channel
        ldy command
        jsr CBM_SETLFS
    }
}

/**
 * @brief Sets the name of the file before opening.
 * 
 * @param filename The name of the file.
 */
void cbm_k_setnam(char* filename) 
{
    char filename_len = (char)strlen(filename);
    asm {
        lda filename_len
        ldx filename
        ldy filename+1
        jsr CBM_SETNAM
    }
}

/**
 * @brief Open a logical file.
 * 
 * @return char The status.
 */
char cbm_k_open() 
{
    char status;
    asm {
        //.byte $db
        jsr CBM_OPEN
        bcs !error+
        lda #$ff
        !error:
        sta status
    }
    return status;
}

/**
 * @brief Close a logical file.
 * 
 * @param channel The channel to close.
 * @return char Status.
 */
char cbm_k_close(char channel) 
{
    char status;
    asm {
        //.byte $db
        lda channel
        jsr CBM_CLOSE
        bcs !error+
        lda #$ff
        !error:
        sta status
    }
    return status;
}


/**
 * @brief Open a channel for input.
 * 
 * @param channel 
 * @return char 
 */
char cbm_k_chkin(char channel)
{
    char status;
    asm {
        ldx channel
        jsr CBM_CHKIN
        bcs !error+
        lda #$ff
        !error:
        sta status
    }
    return status;
}

/**
 * @brief Clear all I/O channels.
 * 
 */
void cbm_k_clrchn() {
    asm {
        jsr CBM_CLRCHN
    }
}


/**
 * @brief Get a character from the input channel.
 * 
 * @return char 
 */
char cbm_k_chrin() 
{
    char value;
    asm {
        //.byte $db
        jsr CBM_CHRIN
        sta value
    }
    return value;
}

/**
 * @brief Read the status of the I/O.
 * 
 * @return char Status.
 */
char cbm_k_readst() 
{
    char status;
    asm {
        //.byte $db
        jsr CBM_READST
        sta status
    }
    return status;
}


/**
 * @brief Load into RAM from a device.
 * 
 * @param address Target address in RAM.
 * @param verify 
 * @return char Status
 */
char cbm_k_load(char* address, char verify) 
{
    char status;
    asm {
        //LOAD. Load or verify file. (Must call SETLFS and SETNAM beforehands.)
        // Input: A: 0 = Load, 1-255 = Verify; X/Y = Load address (if secondary address = 0).
        // Output: Carry: 0 = No errors, 1 = Error; A = KERNAL error code (if Carry = 1); X/Y = Address of last byte loaded/verified (if Carry = 0).
        .byte $db
        ldx address
        ldy address+1
        lda verify
        jsr $ffd5
        bcs !error+
        lda #$ff
        !error:
        sta status
    }
    return status;
}

/**
 * @brief Get a character from keyboard.
 * 
 * @return char The character read.
 */
char getin() 
{
    char ch;
    bram_bank_t bnk;
    bnk = bank_get_bram();
    bank_set_bram(0);
    asm {
        jsr $ffe4
        sta ch
    }
    bank_set_bram(bnk);
    return ch;
}

/**
 * @brief Get current x and y cursor position.
 * @return An unsigned int where the hi byte is the x coordinate and the low byte is the y coordinate of the screen position.
 */
unsigned int cbm_k_plot_get() 
{
    unsigned char x;
    unsigned char y;
    kickasm(uses x, uses y, uses CBM_PLOT) {{
        sec
        jsr CBM_PLOT
        stx y
        sty x
    }}
    return MAKEWORD(x,y);
}

/**
 * @brief Set current cursor position using x and y coordinates.
 * 
 */
void cbm_k_plot_set(unsigned char x, unsigned char y)
{
    kickasm(uses x, uses y, uses CBM_PLOT) {{
        ldx y
        ldy x
        clc
        jsr CBM_PLOT
    }}
}


/**
 * @brief Output a character to the defined channel.
 * 
 */
void cbm_k_chrout(char c) 
{
    asm {
        lda c
        jsr CBM_CHROUT
    }
}

