/// @file
/// Bank selection for C128 and native MEGA65 file operations.
#ifdef __C128__
const unsigned int CBM_SETBNK = 0xff68;
#else
const unsigned int CBM_SETBNK = 0xff6b;
#endif
/// Select data and filename banks before OPEN, LOAD or SAVE.
/// Use banks 0-15 on C128 and 0-5 in native MEGA65 bank mode.
void cbm_k_setbnk(unsigned char dataBank, unsigned char nameBank);
