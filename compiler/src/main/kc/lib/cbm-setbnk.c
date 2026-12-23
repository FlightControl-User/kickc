// C128 and native MEGA65 use different entries with the same bank arguments.
void cbm_k_setbnk(unsigned char dataBank, unsigned char nameBank) {
    asm {
        lda dataBank
        ldx nameBank
        jsr CBM_SETBNK
    }
}
