// Machine-code channels shared by PET and later KERNALs.
#ifndef __CBM2__
unsigned char cbm_k_getin(void)
{
    __mem unsigned char ch;
    asm {
        jsr CBM_GETIN
        sta ch
    }
    return ch;
}

inline void cbm_k_clrchn(void) {
    asm {
        jsr CBM_CLRCHN
    }
}

inline unsigned char cbm_k_chrin(void)
{
    char ch;
    asm {
        jsr CBM_CHRIN
        sta ch
    }
    return ch;
}

inline void cbm_k_chrout(char ch)
{
    asm {
        lda ch
        jsr CBM_CHROUT
    }
}

void cbm_k_clall(void) {
    asm {
        jsr CBM_CLALL
    }
}
#endif
