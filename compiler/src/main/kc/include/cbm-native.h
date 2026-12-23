/// @file
/// Native KERNAL services and IEC bus access.
#include <cbm-standard.h>

unsigned char cbm_k_acptr(void);
void cbm_k_ciout(unsigned char c);
#if !defined(__MEGA65__) || defined(__MEGA65_C64__)
unsigned int cbm_k_iobase(void);
#endif
void cbm_k_listen(unsigned char dev);
void cbm_k_scnkey(void);
/// Send an encoded IEC secondary address, e.g. 0x60 | channel for data.
void cbm_k_second(unsigned char addr);
void cbm_k_talk(unsigned char dev);
/// Send an encoded IEC secondary address after TALK.
void cbm_k_tksa(unsigned char addr);
void cbm_k_unlsn(void);
void cbm_k_untlk(void);
