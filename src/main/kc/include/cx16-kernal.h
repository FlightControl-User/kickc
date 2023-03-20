/**
 * @file cx16-kernal.h
 * Specific kernal routines for the commander x16.
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief CX16 Kernal Wrapper
 * @version 0.1
 * @date 2023-02-19
 * 
 * @copyright Copyright (c) 2023
 * 
 */


const unsigned int CX16_CHRSET = 0xFF62; ///< cbm_x_charset.


/* inline */ void cbm_x_charset(char charset, char *charset); ///< Sets the [character set](https://github.com/commanderx16/x16-docs/blob/master/X16%20Reference%20-%2004%20-%20KERNAL.md#function-name-screen_set_charset). 

#if defined(__CX16__)
#else
#error "Target platform does not support cx16-kernal.h"
#endif



