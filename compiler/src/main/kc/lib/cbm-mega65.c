// In native MEGA65 mode $FFEA scans STOP instead of advancing the clock.

unsigned char cbm_k_scan_stop_key(void) {
    __mem unsigned char pressed;
    asm {
        jsr $ffea
        bpl !pressed+
        lda #0
        jmp !done+
    !pressed:
        lda #1
    !done:
        sta pressed
    }
    return pressed;
}

// CIA1 time of day. A/X/Y hold BCD seconds/minutes/hours, Z holds tenths.
unsigned long cbm_k_rdtim(void) {
    __mem unsigned long timer;
    asm {
        jsr CBM_RDTIM
        sta timer
        stx timer+1
        sty timer+2
        stz timer+3
    }
    return timer;
}

void cbm_k_settim(unsigned long timer) {
    asm {
        lda timer
        ldx timer+1
        ldy timer+2
        ldz timer+3
        jsr CBM_SETTIM
    }
}
