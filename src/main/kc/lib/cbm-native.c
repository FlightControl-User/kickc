// Shared native register and serial bus services.

unsigned char cbm_k_acptr(void) {
    __mem unsigned char value;
    asm {
        jsr $ffa5
        sta value
    }
    return value;
}

// Native MEGA65 reserves $FFF3.
#if !defined(__MEGA65__) || defined(__MEGA65_C64__)
unsigned int cbm_k_iobase(void) {
    __mem unsigned int base;
    asm {
        jsr $fff3
        stx base
        sty base+1
    }
    return base;
}
#endif

void cbm_k_ciout(unsigned char c) {
    asm {
        lda c
        jsr $ffa8
    }
}

void cbm_k_listen(unsigned char dev) {
    asm {
        lda dev
        jsr $ffb1
    }
}

void cbm_k_second(unsigned char addr) {
    asm {
        lda addr
        jsr $ff93
    }
}

void cbm_k_talk(unsigned char dev) {
    asm {
        lda dev
        jsr $ffb4
    }
}

void cbm_k_tksa(unsigned char addr) {
    asm {
        lda addr
        jsr $ff96
    }
}

void cbm_k_unlsn(void) {
    asm {
        jsr $ffae
    }
}

void cbm_k_untlk(void) {
    asm {
        jsr $ffab
    }
}

void cbm_k_scnkey(void) {
    asm {
        jsr $ff9f
    }
}
