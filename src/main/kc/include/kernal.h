/**
 * @file kernal.h
 * @author your name (you@domain.com)
 * @brief Most common CBM Kernal calls with it's dialects in the different CBM kernal family platforms.
 * Please refer to http://sta.c64.org/cbm64krnfunc.html for the list of standard CBM C64 kernal functions.
 * 
 * @version 1.0
 * @date 2023-03-22
 * 
 * @copyright Copyright (c) 2023
 * 
 */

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


/* inline */    void cbm_k_setlfs(char logical, char device, char channel);         ///< Set the logical file channel for a device and channel.
/* inline */    void cbm_k_setnam(char* filename);                                  ///< Set the name of the file before opening.
/* inline */    void cbm_k_open();                                                  ///< Open the current configured logical file.
/* inline */    void cbm_k_close(char logical);                                     ///< Close the logical file.
/* inline */    unsigned char cbm_k_chkin(char logical);                            ///< Set the current logical file as the input.
/* inline */    void cbm_k_clrchn();                                                ///< Reset input channels to default keyboard and screen.
/* inline */    unsigned char cbm_k_chrin();                                        ///< Get a character stream from the current channel.
/* inline */    void cbm_k_chrout(char c);                                          ///< Output a character to the current channel.
/* inline */    unsigned char cbm_k_readst();                                       ///< Read the status of the I/O.
                unsigned char cbm_k_load(char* address, char verify);               ///< Load a file into RAM from a device.
/* inline */    unsigned char cbm_k_getin();                                        ///< Get a character from the current configured channel.
                unsigned int cbm_k_plot_get();                                      ///< Get current x and y cursor position.
                void cbm_k_plot_set(unsigned char x, unsigned char y);              ///< Set current cursor position using x and y coordinates.


#if defined(__CX16__)
#include "cx16-kernal.h"
#elif defined(__PET8032__)
#include "pet-kernal.h"
#endif
