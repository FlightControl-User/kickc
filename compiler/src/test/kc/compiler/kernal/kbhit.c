#pragma target(rt)
// Clear both cursors, then poll twice without consuming the next GETIN character.
#include <conio.h>
#include <cbm.h>

void main() {
    char initial_row = wherey();
    cputcxy(2, 3, 7);
    cbm_k_plot_set(10, 8);
    textcolor(5);
    clrscr();
    cputc(kbhit());
    cputc(kbhit());
    cputc(cbm_k_getin());
    cputc(kbhit());
    cputc(initial_row);
    cputc((char) cbm_k_plot_get());
}
