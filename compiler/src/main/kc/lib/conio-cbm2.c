#include <cbm.h>

// Poll GETIN through the firmware bank. Preserve a fetched key for getch().
unsigned char cbm2_pending_key = 0;
unsigned char kbhit(void) {
    if(!cbm2_pending_key) cbm2_pending_key = cbm_k_getin();
    if(cbm2_pending_key) return 1;
    return 0;
}

unsigned char getch(void) {
    if(!cbm2_pending_key) return cbm_k_getin();
    unsigned char key = cbm2_pending_key;
    cbm2_pending_key = 0;
    return key;
}

unsigned char bgcolor(unsigned char color) {
#ifdef __CBM510__
    unsigned char old = cbm2_peek(15, CBM2_VICII + 0x21);
    cbm2_poke(15, CBM2_VICII + 0x21, color);
    return old & 15;
#else
    return BLACK;
#endif
}

unsigned char bordercolor(unsigned char color) {
#ifdef __CBM510__
    unsigned char old = cbm2_peek(15, CBM2_VICII + 0x20);
    cbm2_poke(15, CBM2_VICII + 0x20, color);
    return old & 15;
#else
    return BLACK;
#endif
}
