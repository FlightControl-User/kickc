// Compile with any KickC PET target. The stock editor prints through the KERNAL.
#include <cbm.h>
#include <pet.h>

void main() {
    cbm_k_chrout(147);
    const char* text = "HELLO FROM KICKC"pu;
    while (*text) cbm_k_chrout(*text++);
    cbm_k_chrout(13);
    DEFAULT_SCREEN[PET_SCREEN_WIDTH - 1] = 42;
}
