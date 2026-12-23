## Overview

This set of sources is designed to demonstrate the functionality of a plot library within the KickC environment. The project consists of a library file that implements basic plotting functions and a demonstration file that utilizes these functions to create a simple snake game. The purpose is to demonstrate how the KickC compiler can handle library functions for graphical plotting, hiding the complexity of the overall program.

#### plot-lib.c

This file contains the implementation of a plot library with basic graphical functions. It demonstrates how to define and export library functions using KickC directives, including internal function calls within the library.

- **cbm_clear:** Clears the screen by filling it with spaces (0x20).
    ```c
    void cbm_clear() {
        unsigned char y, x;
        char* screen_addr = (char*) SCREEN_BASE;
        for (y = 0; y < 25; y++) {
            for (x = 0; x < 40; x++) {
                *screen_addr++ = 0x20;
            }
        }
    }
    ```

- **cbm_plot:** Plots a character on the screen at (x, y).
    ```c
    void cbm_plot(unsigned char c, unsigned char x, unsigned char y) {
        if (x >= 40 || y >= 25) {
            return; // Out of bounds, do nothing
        }
        char* screen_addr = (char*) (SCREEN_BASE + (unsigned int) y * 40 + (unsigned int) x);
        *screen_addr = c;
    }
    ```

- **cbm_line:** Draws a line from (x1, y1) to (x2, y2) using the character c.
    ```c
    void cbm_line(unsigned char c, unsigned char x1, unsigned char y1, unsigned char x2, unsigned char y2) {
        // Bresenham's line algorithm implementation
        // Details omitted for brevity
    }
    ```

The `cbm_clear`, `cbm_plot`, and `cbm_line` functions are exported using the `#pragma lib_export` directive to make them available for use in other programs.

#### snake-library.c

This file contains a demonstration program that uses the functions exported from the plot library. It implements a simple snake game, plotting characters on the screen to represent the snake.

- **Random Number Generation:** Uses an LFSR (Linear Feedback Shift Register) to generate random numbers.
    ```c
    unsigned char get_random() {
        bit = ((lfsr) ^ (lfsr >> 2) ^ (lfsr >> 3) ^ (lfsr >> 4)) & 1;
        lfsr = (lfsr >> 1) | (bit << 7);
        return lfsr;
    }
    ```

- **Snake Game Logic:** Handles the movement, growth, and collision detection for the snake.
    ```c
    void snake_game() {
        unsigned char x = SCREEN_WIDTH / 2;
        unsigned char y = SCREEN_HEIGHT / 2;
        unsigned char snake_x[100];
        unsigned char snake_y[100];
        unsigned char direction = 0;  // 0=right, 1=down, 2=left, 3=up
        unsigned char new_direction;
        snake_x[0] = x;
        snake_y[0] = y;
        cbm_plot(0x51, x, y);

        while (1) {
            // Get random new direction and update snake position
            // Details omitted for brevity
        }
    }
    ```

The program demonstrates how to include and use the functions from the `plot-lib.c` library, including internal function calls within the library to manage graphical plotting and game logic.

### Compilation Instructions

To compile these source files using the KickC compiler, follow these steps:

1. Ensure all source files and necessary library files are in the same directory.
2. Use the appropriate `makefile` to compile the source code.
3. Run the compiled program to see the demonstration of the plot library in action.

### Specific Deployment Models

Consult the directories `mem_stackcall`, `mem_varcall`, `zp_stackcall`, and `zp_varcall` for specific deployment models. Each directory's purpose is to demonstrate how KickC can handle different memory models and calling conventions, and to show the resulting assembler optimizations:

1. **Main Memory using Var Call**
2. **Main Memory using Stack Call**
3. **Zero-Page Memory using Var Call**
4. **Zero-Page Memory using Stack Call**

Each directory contains a makefile ending with the extension `.m` and a `deploy_model.h` file. The makefile includes compilation instructions and lists the path/files being compiled. The `deploy_model.h` file specifies the memory model and calling convention using KickC compiler directives. For details on the compiler directives being used, consult the KickC manual.
