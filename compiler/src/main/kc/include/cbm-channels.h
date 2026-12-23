/// @file
/// Channel, keyboard and screen operations shared by PET and later KERNALs.
const unsigned int CBM_CHKIN  = 0xffc6;
const unsigned int CBM_CHKOUT = 0xffc9;
const unsigned int CBM_CLRCHN = 0xffcc;
const unsigned int CBM_CHRIN  = 0xffcf;
const unsigned int CBM_CHROUT = 0xffd2;
const unsigned int CBM_GETIN  = 0xffe4;
const unsigned int CBM_CLALL  = 0xffe7;

unsigned char cbm_k_chkin(unsigned char channel);
unsigned char cbm_k_chkout(unsigned char channel);
/// Restore the default input and output channels without closing files.
void cbm_k_clrchn(void);
void cbm_k_clall(void);
#define cbm_k_ckout cbm_k_chkout
#define cbm_k_clrch cbm_k_clrchn

unsigned char cbm_k_chrin(void);
void cbm_k_chrout(char ch);
/// Return zero when no key is queued on the keyboard.
unsigned char cbm_k_getin(void);
/// Return the width in the high byte and height in the low byte.
unsigned int cbm_k_screen(void);
/// Return 1 while RUN/STOP is held.
unsigned char cbm_k_stop(void);
