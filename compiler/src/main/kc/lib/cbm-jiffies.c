// Standard 24-bit jiffy clock. Native MEGA65 uses a different time format.
unsigned long cbm_k_rdtim(void) {
    __mem unsigned long timer;
    asm {
        jsr CBM_RDTIM
        sta timer
        stx timer+1
        sty timer+2
        lda #0
        sta timer+3
    }
    return timer;
}

void cbm_k_settim(unsigned long timer) {
    asm {
        lda timer
        ldx timer+1
        ldy timer+2
        jsr CBM_SETTIM
    }
}
