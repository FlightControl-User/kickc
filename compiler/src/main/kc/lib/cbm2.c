// LDA and STA (zp),Y are the two 6509 instructions that use bank $01.
// $04/$05 are reserved by the CBM-II targets for these short transfers.
unsigned char cbm2_peek(unsigned char bank, unsigned int address) {
    __mem unsigned char value;
    asm {
        lda address
        sta $04
        lda address+1
        sta $05
        ldx $01
        lda bank
        sta $01
        ldy #0
        lda ($04),y
        stx $01
        sta value
    }
    return value;
}

void cbm2_poke(unsigned char bank, unsigned int address, unsigned char value) {
    asm {
        lda address
        sta $04
        lda address+1
        sta $05
        ldx $01
        lda bank
        sta $01
        ldy #0
        lda value
        sta ($04),y
        stx $01
    }
}
