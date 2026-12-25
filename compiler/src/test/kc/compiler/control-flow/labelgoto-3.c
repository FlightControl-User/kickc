#pragma target(rt)
// Test labels/goto
// an infinite loop using goto

void main() {
    char * const SCREEN = (char*)0x0400;
    char i=0;
    repeat:
    SCREEN[i++] = '*';
#ifdef __RT__
    if(i==0) return;
#endif
    goto repeat;
}
