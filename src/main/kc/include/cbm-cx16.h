/**
 * @file cbm-cx16.h
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief CBM kernal API dialect and additions to the Commander X16 platform.
 * See the [Commander X16 KERNAL reference](https://github.com/X16Community/x16-docs/blob/master/X16%20Reference%20-%2005%20-%20KERNAL.md).
 *
 * @version 1.0
 * @date 2023-03-22
 *
 * @copyright Copyright (c) 2023
 *
 */

#ifndef __CX16__
#error "Target platform must be CX16"
#endif
#include <cbm-native.h>
#include <cbm-udtim.h>

const unsigned char CX16_SCREEN_MODE_40 = 0x03; // 40x30 text
const unsigned char CX16_SCREEN_MODE_80 = 0x00; // 80x60 text
typedef struct {
    unsigned char mode;
    unsigned char x;
    unsigned char y;
} cx16_k_screen_mode_t;
typedef unsigned char cx16_k_screen_mode_error_t;

const unsigned int CX16_SCREEN_MODE             = 0xFF5F; ///< CX16 Set/Get screen mode.
const unsigned int CX16_SCREEN_SET_CHARSET      = 0xFF62; ///< CX16 Set character set.
const unsigned int CX16_MACPTR                  = 0xFF44; ///< CX16 Faster loading from SDCARD.
const unsigned int CX16_I2C_READ_BYTE           = 0xFEC6; ///< CX16 I2C read byte.
const unsigned int CX16_I2C_WRITE_BYTE          = 0xFEC9; ///< CX16 I2C write byte.


cx16_k_screen_mode_t cx16_k_screen_get_mode();
cx16_k_screen_mode_error_t cx16_k_screen_set_mode(unsigned char mode);
inline bool cx16_k_screen_mode_is_40(cx16_k_screen_mode_t *screen_mode);
inline bool cx16_k_screen_mode_is_80(cx16_k_screen_mode_t *screen_mode);
inline unsigned char cx16_k_screen_mode_get_x(cx16_k_screen_mode_t *screen_mode);

inline unsigned char cx16_k_screen_mode_get_y(cx16_k_screen_mode_t *screen_mode);

void cx16_k_screen_set_charset(char charset, char *offset);
unsigned int cx16_k_macptr(unsigned char bytes, void* buffer);
unsigned int cx16_k_i2c_read_byte(unsigned char device, unsigned char offset);
unsigned char cx16_k_i2c_write_byte(unsigned char device, unsigned char offset, unsigned char value);
