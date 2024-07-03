#pragma encoding(screencode_mixed)
#pragma var_model(zp)
#pragma asm_library
#pragma calling(__varcall)
#pragma asm_export(cbm_plot)
#pragma calling(__phicall)

// Define the base address for the screen
#define SCREEN_BASE 0x0400

// Function to plot a character on the screen at (x, y)
void cbm_plot(unsigned char c, unsigned char x, unsigned char y) {
    // Ensure x and y are within screen bounds
    if(x >= 40 || y >= 25) {
        return; // Out of bounds, do nothing
    }

    // Calculate the screen address
    unsigned int screen_addr = (unsigned int) SCREEN_BASE + (unsigned int) y * 40 + (unsigned int) x;

    // Plot the character
    *((unsigned char*) screen_addr) = c;
}
