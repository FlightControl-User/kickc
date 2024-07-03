#pragma encoding(screencode_mixed)
#pragma var_model(zp)
#pragma asm_library
#pragma calling(__varcall)
#pragma asm_export(cbm_plot, cbm_line)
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

// Function to draw a line from (x1, y1) to (x2, y2) using the character c
void cbm_line(unsigned char c, unsigned char x1, unsigned char y1, unsigned char x2, unsigned char y2) {
    int dx = (int)x2 - (int)x1;
    int dy = (int)y2 - (int)y1;
    unsigned int dx1 = (unsigned int)(dx > 0 ? dx : -dx);
    unsigned int dy1 = (unsigned int)(dy > 0 ? dy : -dy);
    int px = 2 * (int)dy1 - (int)dx1;
    int py = 2 * (int)dx1 - (int)dy1;
    unsigned char x, y;
    unsigned int xe, ye;

    if (dy1 <= dx1) {
        if (dx >= 0) {
            x = x1;
            y = y1;
            xe = x2;
        } else {
            x = x2;
            y = y2;
            xe = x1;
        }
        cbm_plot(c, x, y);
        for (unsigned int i = 0; x < xe; i++) {
            x = x + 1;
            if (px < 0) {
                px = px + 2 * (int)dy1;
            } else {
                y = y + (dy >= 0 ? 1 : -1);
                px = px + 2 * ((int)dy1 - (int)dx1);
            }
            cbm_plot(c, x, y);
        }
    } else {
        if (dy >= 0) {
            x = x1;
            y = y1;
            ye = y2;
        } else {
            x = x2;
            y = y2;
            ye = y1;
        }
        cbm_plot(c, x, y);
        for (unsigned int i = 0; y < ye; i++) {
            y = y + 1;
            if (py <= 0) {
                py = py + 2 * (int)dx1;
            } else {
                x = x + (dx >= 0 ? 1 : -1);
                py = py + 2 * ((int)dx1 - (int)dy1);
            }
            cbm_plot(c, x, y);
        }
    }
}
