// The C128 screen editor sends CHROUT to the active display.
#include <cbm.h>

void main() {
    cbm_k_chrout(147);
    const char* text = "HELLO FROM KICKC ON THE C128"pu;
    while (*text) cbm_k_chrout(*text++);
    cbm_k_chrout(13);
}
