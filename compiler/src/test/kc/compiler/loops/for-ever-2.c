#pragma target(rt)
// Test a for() loop that runs forever

char * const SCREEN = (char*)0x0400;

void main() {
    for (char i=0;;i++) {
        SCREEN[i]++;
#ifdef __RT__
        // Stop after visiting each possible byte index once.
        if(i==255) return;
#endif
    }
}
