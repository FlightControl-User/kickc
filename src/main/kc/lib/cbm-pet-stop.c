// $FFE1 can exit to BASIC on STOP. The ROM keyboard check returns Z to C.
unsigned char cbm_k_stop(void) {
    __mem unsigned char pressed;
    asm {
        jsr PET_CHECK_STOP
        beq !pressed+
        lda #0
        jmp !done+
    !pressed:
        lda #1
    !done:
        sta pressed
    }
    return pressed;
}
