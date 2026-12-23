// Update the KERNAL clock on systems with UDTIM at $FFEA.
void cbm_k_udtim(void) {
#ifdef __PET2001__
    // The first PET ROM adds carry to its clock correction counter.
    asm {
        clc
        jsr $ffea
    }
#else
    asm {
        jsr $ffea
    }
#endif
}
