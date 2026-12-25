#pragma target(c64)
// Plots a dot character on the screen on a Commodore 64.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "plot_lib.i"

void main() {
    cbm_clear();
    cbm_plot(0x51, 4, 7);
    cbm_line(0x51, 2, 4, 35, 22);
}
