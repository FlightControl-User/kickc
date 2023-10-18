/**
 * @file cx16-kernal.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief
 * Please refer to http://sta.c64.org/cbm64krnfunc.html for the list of standard CBM C64 kernal functions.
 * Please refer to the [CX16 programmers reference guide](https://github.com/X16Community/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md) for the detailed list
 * of APIs backward compatible with the C64.

 * @version 0.2
 * @date 2023-07-01
 *
 * @copyright Copyright (c) 2023
 *
 */

#include <cx16.h>
#include <cx16-kernal.h>

/**
 * @brief Read a byte at a given offset from a given I2C device.
 * Description: The routine i2c_read_byte reads a single byte  
 * at offset .Y from I2C device .X and returns the result in .A.  
 * .C is 0 if the read was successful, and 1 if no such device exists.
 * @example
 * LDX #$6F ; RTC device
 * LDY #$20 ; start of NVRAM inside RTC
 * JSR i2c_read_byte ; read first byte of NVRAM
*/
unsigned int cx16_k_i2c_read_byte(unsigned char device, unsigned char offset)
{
    unsigned int result;
    asm {
        ldx device
        ldy offset
        stz result+1
        jsr CX16_I2C_READ_BYTE
        sta result
        rol result+1
    };
    return result;
}

/**
 * @brief Write a byte at a given offset to a given I2C device
 * The routine i2c_write_byte writes the byte in .A at offset .Y of I2C device .X. 
 * .C is 0 if the write was successful, and 1 if no such device exists.
 *
 * 
 * @param device The I2C device address
 * @param offset The offset to write to
 * @param value The value to write
 * @return unsigned int The result of the operation, which is larger than 256 if there is an error.
 * 
 */
inline unsigned char cx16_k_i2c_write_byte(unsigned char device, unsigned char offset, unsigned char value)
{
    unsigned char result;
    asm {
        ldx device
        ldy offset
        lda value
        stz result
        jsr CX16_I2C_WRITE_BYTE
        rol result
    };
    return result;
}


/**
 * @brief Read a number of bytes from the sdcard using kernal macptr call.
 * BRAM bank needs to be set properly before the load between adressed A000 and BFFF.
 *
 * @return x the size of bytes read
 * @return y the size of bytes read
 * @return if carry is set there is an error
 */
unsigned int cx16_k_macptr(unsigned char bytes, void* buffer)
{
    unsigned int bytes_read;
    {asm {
        lda bytes
        ldx buffer
        ldy buffer+1

        clc  // needed from R42 of the CX16 commander rom to ensure MACPTR is progressing the read address.
        // .byte $db
        jsr CX16_MACPTR
        stx bytes_read
        sty bytes_read+1
        bcc !+
        lda #$FF
        sta bytes_read
        sta bytes_read+1
        !:
    }}
    return bytes_read;
}

/**
 * @brief Gets the screen mode.
 *
 * @return cx16_k_screen_mode_t A structure containing the mode, x and y results.
 */
cx16_k_screen_mode_t cx16_k_screen_get_mode() {

    cx16_k_screen_mode_t screen_mode;
    char mode;
    char x;
    char y;

    {asm {
        sec
        jsr CX16_SCREEN_MODE
        sta mode
        stx x
        sty y
    }}

    screen_mode.mode = mode;
    screen_mode.x = x;
    screen_mode.y = y;

    return screen_mode;
}

/**
 * @brief Sets the screen mode.
 *
 * @return cx16_k_screen_mode_error_t Contains 1 if there is an error.
 */
cx16_k_screen_mode_error_t cx16_k_screen_set_mode(unsigned char mode) {

    cx16_k_screen_mode_error_t error = 0;

    {asm {
        clc
        lda mode
        jsr CX16_SCREEN_MODE
        rol error
    }}

    return error;
}

inline bool cx16_k_screen_mode_is_40(cx16_k_screen_mode_t *screen_mode) {
    return screen_mode->mode == CX16_SCREEN_MODE_40;
}

inline bool cx16_k_screen_mode_is_80(cx16_k_screen_mode_t *screen_mode) {
    return screen_mode->mode == CX16_SCREEN_MODE_80;
}

inline unsigned char cx16_k_screen_mode_get_x(cx16_k_screen_mode_t *screen_mode) {
    return screen_mode->x;
}

inline unsigned char cx16_k_screen_mode_get_y(cx16_k_screen_mode_t *screen_mode) {
    return screen_mode->y;
}

cx16_k_screen_mode_error_t cx16_k_screen_set_mode(unsigned char mode);


/**
 * @brief Sets the [character set](https://github.com/commanderx16/x16-docs/blob/master/X16%20Reference%20-%2004%20-%20KERNAL.md#function-name-screen_set_charset).
 *
 * @param charset The code of the charset to copy.
 * @param offset The offset of the character set in ram.
 */
inline void cx16_k_screen_set_charset(char charset, char *offset) {

    {asm {
        lda charset
        ldx <offset
        ldy >offset
        jsr CX16_SCREEN_SET_CHARSET
    }}
}
