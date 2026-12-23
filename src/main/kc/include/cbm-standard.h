/// @file
/// Register-based KERNAL interface introduced on the VIC-20.
/// The file API follows the flag-first LOAD convention of cc65's cbm.h.
#include <cbm-channels.h>

#define CBM_READ  0
#define CBM_WRITE 1
#define CBM_SEQ   2

const unsigned int CBM_SETMSG = 0xff90;
const unsigned int CBM_READST = 0xffb7;
const unsigned int CBM_SETLFS = 0xffba;
const unsigned int CBM_SETNAM = 0xffbd;
const unsigned int CBM_OPEN   = 0xffc0;
const unsigned int CBM_CLOSE  = 0xffc3;
const unsigned int CBM_LOAD   = 0xffd5;
const unsigned int CBM_SAVE   = 0xffd8;
const unsigned int CBM_SETTIM = 0xffdb;
const unsigned int CBM_RDTIM  = 0xffde;
const unsigned int CBM_STOP   = 0xffe1;
const unsigned int CBM_SCREEN = 0xffed;
const unsigned int CBM_PLOT   = 0xfff0;

/// Select the logical file number, device and secondary address.
void cbm_k_setlfs(unsigned char channel, unsigned char device, unsigned char command);
void cbm_k_setnam(const char* filename);
/// Return zero on success or the KERNAL error.
unsigned char cbm_k_open(void);
void cbm_k_close(unsigned char channel);
unsigned char cbm_k_readst(void);
void cbm_k_setmsg(unsigned char flags);
/// Load (flag 0) or verify (1). Return the exclusive end address, or null on error.
/// Check READST bit 4 for a verification mismatch on the C64 and RT.
char* cbm_k_load(unsigned char flag, char* addr);
/// Save [start,end) as a PRG. Zero means success.
unsigned char cbm_k_save(char* start, char* end);

/// Return the column in the high byte and row in the low byte.
unsigned int cbm_k_plot_get(void);
void cbm_k_plot_set(unsigned char x, unsigned char y);
/// Read or set the 24-bit clock in 1/60 second units.
/// Native MEGA65 uses packed BCD $0THHMMSS with tenths T instead.
unsigned long cbm_k_rdtim(void);
void cbm_k_settim(unsigned long timer);
