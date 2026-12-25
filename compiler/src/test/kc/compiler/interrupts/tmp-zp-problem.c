#pragma target(c64)
// Regression for an IRQ overwriting foreground fragment scratch.
#include <c64.h>
#include <6502.h>

// Setup the IRQ routine
void main() {
    SEI();
    *KERNEL_IRQ = &irq;
    CLI();

    for(;;) {
        for(char i=0;i<10;i++)
            for(char j=0;j<10;j++) {
                // The X+Y fragment may need a temporary byte.
                char k = i+j;
                if(k>0x80) {
                    // A clobbered temporary can make this impossible branch fire.
                    VICII->BORDER_COLOR++;
                }
            }
    }
}

__mem char * volatile ptr = (char*)0xff00;


// The Interrupt Handler
__interrupt(rom_sys_c64) void irq() {
    *BG_COLOR = WHITE;
    // The pointer needs a private consecutive zero-page pair during indirection.
    (*ptr)++;
    *BG_COLOR = BLACK;
}
