// Plots a dot character on the screen on a Commodore 64.
// Uses plot_lib library to draw the characters.
// Consult the readme.md for details.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "plot_lib.p"

void main() {
    cbm_clear();
    cbm_plot(4,7,0x51);
    cbm_line(0x51,2,4,35,22);
}