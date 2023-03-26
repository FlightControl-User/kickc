/**
 * @brief CBM kernal calls and kernal registry currently modelled in kickc. 
 * 
 */

// Common CBM Kernal Routines

const unsigned int CBM_SETNAM = 0xFFBD; ///< Set the name of a file.
const unsigned int CBM_SETLFS = 0xFFBA; ///< Set the logical file.
const unsigned int CBM_OPEN   = 0xFFC0; ///< Open the file for the current logical file.
const unsigned int CBM_CHKIN  = 0xFFC6; ///< Set the logical channel for input.
const unsigned int CBM_READST = 0xFFB7; ///< Check I/O errors.
const unsigned int CBM_CHRIN  = 0xFFCF; ///< Read a character from the current channel for input.
const unsigned int CBM_CLOSE  = 0xFFC3; ///< Close a logical file.
const unsigned int CBM_CLRCHN = 0xFFCC; ///< Close all logical files.
const unsigned int CBM_LOAD   = 0xFFD5; ///< Load a logical file.
const unsigned int CBM_PLOT   = 0xFFF0; ///< Set or get current cursor location.
const unsigned int CBM_CHROUT = 0xFFD2; ///< Output a character.
const unsigned int CBM_MACPTR = 0xFF44; ///< CX16 Faster loading from SDCARD.


/* inline */ void cbm_k_setlfs(char channel, char device, char command);
/* inline */ void cbm_k_setnam(char* filename);
/* inline */ void cbm_k_open();
/* inline */ void cbm_k_close(char channel);
/* inline */ unsigned char cbm_k_chkin(char channel);
/* inline */ unsigned char cbm_k_chrin();
/* inline */ unsigned int cbm_k_macptr(unsigned char bytes, void* buffer); 
/* inline */ unsigned char cbm_k_readst();
/* inline */ unsigned char cbm_k_load(char* address, char verify);
/* inline */ unsigned char getin();
/* inline */ unsigned int cbm_k_plot_get();
/* inline */ void cbm_k_plot_set(unsigned char x, unsigned char y);
/* inline */ void cbm_k_chrout(char c);




#if defined(__CX16__)
#include "cx16-kernal.h"
#elif defined(__PET8032__)
#include "pet-kernal.h"
#else
#error "Target platform does not support kernal.h"
#endif