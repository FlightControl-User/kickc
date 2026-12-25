#pragma target(c64)

#include "deploy_model.h"

#include "calc-lib.i"

__export unsigned char r;

__export char* screen = (char*)0x0400;

void main() {

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = 32;
        }
    }

    screen = (char*)0x0400;

    r = 15;
    *screen++ = r;

    r = plus(5, 6);
    *screen++ = r;

    r = min(53, 20);
    *screen++ = r;
}
