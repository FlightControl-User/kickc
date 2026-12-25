#pragma target(rt)
// Test using some simple supported string escape characters in PETSCII

#pragma encoding(petscii_mixed)

char MESSAGE[] = "hello\nworld\\";

#pragma zp_reserve(0xff)
char* const memA = (char*)0xff;

void main() {
    char i=0;
    while(MESSAGE[i])
        chrout(MESSAGE[i++]);
}

void chrout(char c) {
    *memA = c;
    asm {
        lda memA
        jsr $ffd2
        }
}
