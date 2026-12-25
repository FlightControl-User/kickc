#pragma target(c64)
// Plots a dot character on the screen on a Commodore 64.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "plot_lib.i"

#define SCREEN_BASE (char*)0x0400

char* screen = SCREEN_BASE;

void main() {

    for(char x = 0; x < 40; x++) {
        for(char y = 0; y < 25; y++) {
            *screen++ = 32;
        }
    }

    screen = SCREEN_BASE;

    cbm_plot(0x51, 4, 7);
}
