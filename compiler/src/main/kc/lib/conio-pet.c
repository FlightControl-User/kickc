#include <cbm.h>

// Poll the native ROM keyboard queue without removing a character.
unsigned char kbhit(void) {
#ifdef __PET2001__
    volatile unsigned char* const count = (unsigned char*)0x020d;
#else
    volatile unsigned char* const count = (unsigned char*)0x009e;
#endif
    if(*count) return 1;
    return 0;
}

unsigned char bgcolor(unsigned char color) {
    return BLACK;
}

unsigned char bordercolor(unsigned char color) {
    return BLACK;
}

unsigned char getch(void) {
    return cbm_k_getin();
}
