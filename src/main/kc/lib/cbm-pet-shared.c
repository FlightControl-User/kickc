// Channel errors enter BASIC. A normal return indicates success.
unsigned char cbm_k_chkin(unsigned char channel) {
    asm {
        ldx channel
        jsr CBM_CHKIN
    }
    return 0;
}

unsigned char cbm_k_chkout(unsigned char channel) {
    asm {
        ldx channel
        jsr CBM_CHKOUT
    }
    return 0;
}

unsigned int cbm_k_screen(void) {
    return MAKEWORD(PET_SCREEN_WIDTH, 25);
}
