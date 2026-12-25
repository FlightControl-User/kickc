#pragma target(rt)
// Demonstrates inline ASM using a variable (res)
#ifdef __RT__
// Provide a local channel for standalone RT runs. Close clobbers A, so the
// caller must save the transformed channel number before calling CLRCHN.
__address(0x1000) char CHANNEL[9] = kickasm {{
    txa
    rts
    nop
    eor #$55
    rts
    lda #0
    rts
}};
#endif

void main() {
    char * const SCREEN = (char*)0x1009;
    char x = fgetc(7);
    *SCREEN = x;
}

#ifdef __RT__
char * const CHKIN = CHANNEL;
char * const GETIN = CHANNEL + 3;
char * const CLRCHN = CHANNEL + 6;
#else
char * const CHKIN = (char*)0x1000;
char * const GETIN = (char*)0x1003;
char * const CLRCHN = (char*)0x1006;
#endif

char fgetc(byte channel)
{
    char ret;
    asm {
        ldx channel
        jsr CHKIN
        jsr GETIN
        sta ret
        jsr CLRCHN
    }
    return ret;
}
