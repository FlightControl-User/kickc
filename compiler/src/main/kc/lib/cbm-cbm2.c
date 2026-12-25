// The bridge at $0200 patches the low byte of a bank 15 JSR.
unsigned char cbm2_kernal(unsigned char vector, unsigned char value) {
    __mem unsigned char result;
    asm {
        ldx value
        lda vector
        jsr $0200
        sta result
    }
    return result;
}

unsigned char cbm_k_chkin(unsigned char channel) {
    cbm2_kernal(0xc6, channel);
    return 0;
}

unsigned char cbm_k_chkout(unsigned char channel) {
    cbm2_kernal(0xc9, channel);
    return 0;
}

void cbm_k_clrchn(void) { cbm2_kernal(0xcc, 0); }
void cbm_k_clall(void) { cbm2_kernal(0xe7, 0); }
unsigned char cbm_k_chrin(void) { return cbm2_kernal(0xcf, 0); }
void cbm_k_chrout(char ch) { cbm2_kernal(0xd2, ch); }
unsigned char cbm_k_getin(void) { return cbm2_kernal(0xe4, 0); }
unsigned int cbm_k_screen(void) { return MAKEWORD(CBM2_COLUMNS, 25); }
unsigned char cbm_k_stop(void) {
    if(!cbm2_kernal(0xe1, 0)) return 1;
    return 0;
}
