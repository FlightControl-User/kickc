#pragma target(c64)

#include "calc-lib.i"

volatile __address(0x00) unsigned char BRAM = 0;
volatile __address(0x01) unsigned char BROM = 4;

__export char* screen = (char*)0x0400;

void main() {

    char r;

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = BRAM;
        }
    }

    screen = (char*)0x0400;

    r = 15;
    *screen++ = r;

    r = plus(2, 4);
    *screen++ = r-1;

    r = plus(9, 7);
    *screen++ = r;

    r = min(31, 8);
    *screen++ = r;

    r = min(38, 15);
    *screen++ = r;

    r = plus(11, 12);
    *screen++ = r;

}
