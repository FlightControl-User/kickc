#pragma target(rt)
// Check that two heap allocations retain independent byte patterns.

#include <stdlib.h>

void main() {
    unsigned char* buf1 = malloc(100);
    unsigned char* buf2 = malloc(100);
    for(unsigned char i:0..99) {
        buf1[i] = i;
        buf2[i] = 255-i;
    }
#ifndef __RT__
    free(buf1);
    free(buf2);
#endif
    unsigned char* screen = (char*)0x0400;
    screen[0] = *buf1;
    screen[1] = *buf2;
#ifdef __RT__
    free(buf1);
    free(buf2);
#endif
}
