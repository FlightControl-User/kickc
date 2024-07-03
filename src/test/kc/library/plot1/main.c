// Plots a dot character on the screen on a Commodore 64.
// Uses plot_lib library to draw the characters.
// Consult the readme.md for details.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "plot_lib.p"

#define SCREEN_BASE (char*)0x0400

char* screen = SCREEN_BASE;

void main() {

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = 32;
        }
    }

    screen = SCREEN_BASE;

    cbm_plot(4,7,0x51);
}