// Build unchanged on all five CBM-II models.
#include <cbm.h>
#include <conio.h>

void main() {
    clrscr();
    cputs("kickc");
    cbm2_poke(15, CBM2_SCREEN + 5, screensizex());
    cbm2_poke(15, CBM2_SCREEN + 6, cbm2_peek(15, CBM2_SCREEN));
    cbm2_poke(15, CBM2_SCREEN + 7, (char)cbm_k_screen());
    cbm_k_chrout(13);
}
