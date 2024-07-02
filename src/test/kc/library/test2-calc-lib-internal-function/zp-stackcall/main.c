#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc_lib.p"

#include <stdio.h>
#include <printf.h>

__export char* screen = (char*)0x0400;

void main() {

    char r;

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = 32;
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