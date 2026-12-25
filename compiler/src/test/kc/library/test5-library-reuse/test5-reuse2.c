#pragma target(c64)

#include "deploy_model.h"

#include "calc-lib.i"

__export char* screen = (char*)0x0400;

void main() {

    char r;

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = 32;
        }
    }

    screen = (char*)0x0400;

    for(char i=0; i<3; i++) {
        r = plus(i, i+1);
        *screen++ = r-1;
    }

    for(char i=0; i<3; i++) {
        r = plus(i+2, i-2);
        r = r + min(i+2,i-2);
        *screen++ = r-1;
    }
}
