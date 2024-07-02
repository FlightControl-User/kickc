#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc_lib.p"

#include <stdio.h>
#include <printf.h>

__export char* screen = (char*)0x0400;

void main() {

    unsigned long r;

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = 32;
        }
    }

    screen = (char*)0x0400;

    r = 15;
    *screen++ = r;

    r = min(65814, 65792);
    *screen++ = r;

    r = plus((unsigned int)517, (unsigned int)523);
    *screen++ = r;

    r = min(160, 68);
    *screen++ = r;

    r = min(3436908, 3436816);
    *screen++ = r;

    r = plus(11, 12);
    *screen++ = r;

}