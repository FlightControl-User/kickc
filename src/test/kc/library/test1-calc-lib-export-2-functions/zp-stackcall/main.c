// Prints OK! at the top of the screen on a Commodore 64.
// Uses calc_lib library to calculate the letters and symbols.
// Consult the readme.md for details.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc_lib.p"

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