/**
 * @file c64-kernal.h
 * @brief CBM KERNAL wrappers for C64-family platforms.
 */
#ifndef KICKC_C64_KERNAL_H
#define KICKC_C64_KERNAL_H

const unsigned int CBM_SETNAM = 0xFFBD;
const unsigned int CBM_SETLFS = 0xFFBA;
const unsigned int CBM_OPEN   = 0xFFC0;
const unsigned int CBM_CHKIN  = 0xFFC6;
const unsigned int CBM_READST = 0xFFB7;
const unsigned int CBM_CHRIN  = 0xFFCF;
const unsigned int CBM_GETIN  = 0xFFE4;
const unsigned int CBM_CLOSE  = 0xFFC3;
const unsigned int CBM_CLRCHN = 0xFFCC;
const unsigned int CBM_LOAD   = 0xFFD5;
const unsigned int CBM_PLOT   = 0xFFF0;
const unsigned int CBM_CHROUT = 0xFFD2;

void cbm_k_setlfs(char channel, char device, char command);
void cbm_k_setnam(char* filename);
void cbm_k_open();
void cbm_k_close(char channel);
unsigned char cbm_k_chkin(char channel);
unsigned char cbm_k_chrin();
void cbm_k_clrchn();
unsigned char cbm_k_getin();
unsigned char cbm_k_readst();
unsigned char cbm_k_load(char* address, char verify);
unsigned int cbm_k_plot_get();
void cbm_k_plot_set(unsigned char x, unsigned char y);
void cbm_k_chrout(char c);

#endif