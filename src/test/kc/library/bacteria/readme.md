Here's the README file for the provided set of sources:

---

# Bacteria Simulation Compilation Briefing

## Overview

This set of sources is designed to demonstrate the KickC library functionality.

The project consists of several C source files that simulate bacterial behavior, including reproduction, mutation, survival, and environmental influence. The purpose is to demonstrate how the KickC compiler can handle different memory models and calling conventions, and to show the resulting assembler and linker operations.

### Files

1. **bacteria-environmental.c**
2. **bacteria-library.c**
3. **bacteria-mutation.c**
4. **bacteria-rand.c**
5. **bacteria-reproduction.c**
6. **bacteria-survival.c**
7. **bacteria-typedefs.h**

### File Descriptions

1. **bacteria-environmental.c**
    - Defines the function `environmental_influence` which applies environmental effects on bacteria.
    ```c
    void environmental_influence(char* new_grid, unsigned int index) {
        if ((rand() & 3) == 0) {  // 1/4 chance, increasing environmental death probability
            new_grid[index] = DEAD;
        }
    }
    ```

2. **bacteria-library.c**
    - Contains the main logic of the simulation, initializing the grid and running the simulation loop.
    ```c
    void initialize_grid() {
        for (unsigned int i = 0; i < GRID_WIDTH * GRID_HEIGHT; i++) {
            unsigned int r = rand() & 3;
            if (r == 0) {
                grid[i] = ALIVE;  // 25% chance of being alive
            } else if (r == 1) {
                grid[i] = MUTATED;  // 25% chance of being mutated
            } else {
                grid[i] = DEAD;  // 50% chance of being dead
            }
        }
    }

    int main() {
        initialize_grid();
        debug_print_grid(); // Print initial grid state for debugging
        main_loop();
        return 0;
    }
    ```

3. **bacteria-mutation.c**
    - Defines the function `mutation` which introduces mutations in bacteria.
    ```c
    void mutation(char* new_grid, unsigned int index) {
        if ((rand() & 7) == 0) {  // 1/8 chance for higher mutation rate
            new_grid[index] = MUTATED;
        }
    }
    ```

4. **bacteria-rand.c**
    - Provides a simple pseudo-random number generator function `rand`.
    ```c
    unsigned int rand() {
        seed ^= seed << 13;
        seed ^= seed >> 17;
        seed ^= seed << 5;
        return seed;
    }
    ```

5. **bacteria-reproduction.c**
    - Defines the function `reproduction` which handles bacterial reproduction.
    ```c
    void reproduction(char* grid, char* new_grid, unsigned int index, unsigned int live_neighbors) {
        if (grid[index] == DEAD && live_neighbors == 3) {
            new_grid[index] = ALIVE;
        }
    }
    ```

6. **bacteria-survival.c**
    - Defines the function `basic_survival` which determines bacterial survival based on neighbors.
    ```c
    void basic_survival(char* grid, char* new_grid, unsigned int index, unsigned int live_neighbors) {
        if (live_neighbors < 2 || live_neighbors > 3) { // Standard Conway's Game of Life rules
            new_grid[index] = DEAD;
        } else {
            new_grid[index] = grid[index];
        }
    }
    ```

7. **bacteria-typedefs.h**
    - Contains type definitions and constants used in the simulation.
    ```c
    #define GRID_WIDTH 32
    #define GRID_HEIGHT 24
    #define SCREEN_WIDTH 40
    #define SCREEN_HEIGHT 24
    #define SCREEN_SIZE (SCREEN_WIDTH * SCREEN_HEIGHT)
    #define SCREEN_START 0x0400

    #define ALIVE 1
    #define DEAD 0
    #define MUTATED 2
    ```

### Specific Deployment Models

Consult the directories `mem_stackcall`, `mem_varcall`, `zp_stackcall`, and `zp_varcall`. Each directory's purpose is to demonstrate how KickC can handle the different memory models and calling conventions, and to show the resulting assembler optimizations:

1. **Main Memory using Var Call**
2. **Main Memory using Stack Call**
3. **Zero-Page Memory using Var Call**
4. **Zero-Page Memory using Stack Call**

Each directory contains a makefile ending with the extension `.m` and a `deploy_model.h` file. The makefile includes compilation instructions and lists the path/files being compiled. The `deploy-model.h` file specifies the memory model and calling convention using KickC compiler directives. For details on the compiler directives being used, consult the KickC manual.

---