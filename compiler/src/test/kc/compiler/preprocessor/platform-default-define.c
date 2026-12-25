#pragma target(rt)
// Both RT targets identify as RT, independent of the C64 target.

char* const SCREEN = (char*)0x0400;

void main() {
    #if defined(__RT__) && !defined(__C64__)
    SCREEN[0] = 'a';
    #else
    SCREEN[0] = 'b';
    #endif
}
