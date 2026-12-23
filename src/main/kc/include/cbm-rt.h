/// @file
/// API-only KERNAL for RT and RTX.
#ifndef __RT__
#error "Target platform must be RT"
#endif
#include <cbm-standard.h>

/// RT extensions for the standard display and keyboard queue.
const unsigned int CBM_CLRSCR = 0xff7b;
const unsigned int CBM_KBHIT  = 0xff7e;
void cbm_k_clrscr(unsigned char color);
unsigned char cbm_k_kbhit(void);
