/**
 * @file kernal.h
 * @author Sven Van de Velde (sven.van.de.velde@telenet.com)
 * @brief Most common CBM Kernal calls with it's dialects in the different CBM kernal family platforms.
 * Please refer to http://sta.c64.org/cbm64krnfunc.html for the list of standard CBM C64 kernal functions.
 * 
 * @version 1.0
 * @date 2023-03-22
 * 
 * @copyright Copyright (c) 2023
 * 
 */


/**
 * @brief Set the logical file channel.
 *
 * @param logical the logical handle number.
 * @param device the device number.
 * @param channel the channel number.
 */
void cbm_k_setlfs(char logical, char device, char channel)
{
    {asm {
        lda logical
        ldx device
        ldy channel
        jsr CBM_SETLFS
    }}
}

/**
 * @brief Set the name of the file before opening.
 *
 * @param filename The name of the file.
 */
void cbm_k_setnam(char* filename)
{
    char filename_len = (char)strlen(filename);
    {asm {
        lda filename_len
        ldx filename
        ldy filename+1
        jsr CBM_SETNAM
    }}
}

/**
 * @brief Open the current configured channel or file.
 * Before opening, the cbm_k_setlfs() and optionally cbm_k_setnam() API must be called!
 *
 * @return char The status.
 */
void cbm_k_open()
{
    {asm {
        //.byte $db
        jsr CBM_OPEN
    }}
}

/**
 * @brief Close a logical handle.
 *
 * @param logical The logical handle to close.
 * @return char Status.
 */
void cbm_k_close(char logical)
{

    {asm {
      //   .byte $db
        lda logical
        jsr CBM_CLOSE
    }}
}


/**
 * @brief Set the current logical file as the input.
 * The logical configuration needs first to be setup using cbm_k_setlfs().
 *
 * @param logical The logical file handle pointing to the channel. So this function does NOT receive the actual channel number, the the logical handle!
 * @return char
 */
unsigned char cbm_k_chkin(char logical)
{
    char status;
    {asm {
        ldx logical
        jsr CBM_CHKIN
        sta status
    }}
    return status;
}


/**
 * @brief Reset input channels to default keyboard and screen.
 *
 */
void cbm_k_clrchn() {
    {asm {
        jsr CBM_CLRCHN
    }}
}


/**
 * @brief Get a character stream from the current channel.
 *
 * @return char
 */
unsigned char cbm_k_chrin()
{
    char ch;
    {asm {
        jsr CBM_CHRIN
        sta ch
    }}
    return ch;
}

/**
 * @brief Output a character to the current channel.
 * Use cbm_k_readst() to interprete the I/O result of the output action.
 *
 * @param ch The character to be output to the current channel.
 * 
 */
void cbm_k_chrout(char ch)
{
    {asm {
        lda ch
        jsr CBM_CHROUT
    }}
}


/**
 * @brief Read the status of the I/O.
 *
 * @return char Status.
 */
unsigned char cbm_k_readst()
{
    char status;
    {asm {
        jsr CBM_READST
        sta status
    }}
    return status;
}


/**
 * @brief Load a file into RAM from a device.
 *
 * @param address Target address in RAM.
 * @param verify
 * @return char Status
 */
unsigned char cbm_k_load(char* address, char verify)
{
    __mem unsigned char status;
    {asm {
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
    }}
    return status;
}

/**
 * @brief Get a character from the current configured channel. If the channel is other than 0, the API will use the CHRIN routine to read the data stream.
 * Call cbm_k_chkin() to configure the channel to be read.
 *
 * @return char The character read.
 */
unsigned char cbm_k_getin()
{
    unsigned char ch;
    {asm {
        jsr $ffe4
        sta ch
    }}
    return ch;
}

/**
 * @brief Get current x and y cursor position.
 * @return An unsigned int where the hi byte is the x coordinate and the low byte is the y coordinate of the screen position.
 */
unsigned int cbm_k_plot_get()
{
    __mem unsigned char x;
    __mem unsigned char y;
    {kickasm(uses x, uses y, uses CBM_PLOT) {{
        sec
        jsr CBM_PLOT
        stx y
        sty x
    }}}
    return MAKEWORD(x,y);
}

/**
 * @brief Set current cursor position using x and y coordinates.
 *
 */
void cbm_k_plot_set(unsigned char x, unsigned char y)
{
    {kickasm(uses x, uses y, uses CBM_PLOT) {{
        ldx y
        ldy x
        clc
        jsr CBM_PLOT
    }}}
}



