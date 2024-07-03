// Plots a dot character on the screen on a Commodore 64.
// Uses plot_lib library to draw the characters.
// Consult the readme.md for details.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)
#pragma zp_reserve(0x00..0x16)

#include "plot_lib.p"

#define SCREEN_WIDTH 40
#define SCREEN_HEIGHT 25

unsigned char step = 0;

unsigned char lfsr = 0;  // Initial seed
unsigned char bit;
unsigned char length = 1;

void get_random_seed() {
    // Read the low and high bytes of CIA timer A
    lfsr = *((unsigned char*)0xD012);
}

unsigned char get_random() {
    /*
       taps: 8 6 5 4; characteristic polynomial: x^8 + x^6 + x^5 + x^4 + 1
       This is a common set of taps for an 8-bit LFSR.
    */
    bit = ((lfsr) ^ (lfsr >> 2) ^ (lfsr >> 3) ^ (lfsr >> 4)) & 1;
    lfsr = (lfsr >> 1) | (bit << 7);
    return lfsr;
}

void delay(unsigned int cycles) {
    unsigned int i;
    for (i = 0; i < cycles; i++) {
        // Empty loop for delay
    }
}

void snake_game() {
    unsigned char x = SCREEN_WIDTH / 2;
    unsigned char y = SCREEN_HEIGHT / 2;
    unsigned char snake_x[100];
    unsigned char snake_y[100];
    unsigned char direction = 0;  // 0=right, 1=down, 2=left, 3=up
    unsigned char new_direction;

    // Initial position of the snake
    snake_x[0] = x;
    snake_y[0] = y;
    cbm_plot(0x51, x, y);

    while (1) {

        // Get random new direction
        if(get_random() % 32 <= 15 && step > 3 ) {
            new_direction = get_random() & 3;
            cbm_plot(new_direction+48, 0, 0);
            get_random_seed();
            step = 0;
        }

        // Prevent 180 degree turn
        if (((direction + 2) & 3) != new_direction) {
            direction = new_direction;
        }

        // Update snake position
        switch (direction) {
            case 0: x++; if (x >= SCREEN_WIDTH) x = 0; break;  // Move right
            case 1: y++; if (y >= SCREEN_HEIGHT) y = 0; break; // Move down
            case 2: if (x == 0) x = SCREEN_WIDTH - 1; else x--; break; // Move left
            case 3: if (y == 0) y = SCREEN_HEIGHT - 1; else y--; break; // Move up
        }

        // Check for collision with itself
        for (unsigned int i = 0; i < length; i++) {
            if (snake_x[i] == x && snake_y[i] == y) {
                return;  // Game over
            }
        }

        // Move the snake
        for (unsigned int i = length; i > 0; i--) {
            snake_x[i] = snake_x[i - 1];
            snake_y[i] = snake_y[i - 1];
        }
        snake_x[0] = x;
        snake_y[0] = y;

        // Plot the new head and clear the tail
        cbm_plot(0x51, x, y);
        cbm_plot(0x20, snake_x[length], snake_y[length]);

        // Increase snake length every 4 steps
        step++;
        if (length < 100 && (step % 4) == 0) {
            length++;
        }

        delay(1000);
    }
}

void main() {
    while(1) {
        get_random_seed();
        cbm_clear();
        snake_game();
        length = 1;
    }
}

