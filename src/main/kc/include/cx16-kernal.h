/**
 * @file cx16-kernal.h
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief CX16 Kernal Wrapper
 * @version 0.1
 * @date 2022-01-29
 *
 * @copyright Copyright (c) 2022
 *
 */

const unsigned int CX16_K_SCREEN_SET_CHARSET = 0xFF62;  ///< CX16 Set character set.
const unsigned int CX16_K_MACPTR = 0xFF44; ///< CX16 Faster loading from SDCARD.


unsigned int cx16_k_macptr(unsigned char bytes, void* buffer);
void cx16_k_screen_set_charset(char charset, char *offset);

