// Host calls for both RT instruction sets.
#include "cbm-jiffies.c"

void cbm_k_clrscr(unsigned char color) {
    asm {
        lda color
        jsr CBM_CLRSCR
    }
}

unsigned char cbm_k_kbhit(void) {
    __mem unsigned char pending;
    asm {
        jsr CBM_KBHIT
        sta pending
    }
    return pending;
}
