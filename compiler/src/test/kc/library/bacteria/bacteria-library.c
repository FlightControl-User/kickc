#pragma target(c64)

#include "bacteria-typedefs.h"
#include <bacteria-survival.i>
#include <bacteria-environmental.i>
#include <bacteria-mutation.i>
#include <bacteria-reproduction.i>
#include <bacteria-rand.i>

#pragma calling(__phicall)

// Define the memory array starting at 0x8000
unsigned char *memory = (unsigned char *)SCREEN_START;

unsigned char grid[GRID_WIDTH * GRID_HEIGHT];
unsigned char new_grid[GRID_WIDTH * GRID_HEIGHT];
unsigned char screen[SCREEN_SIZE];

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

void debug_print_grid() {
    unsigned int screen_index = 0;
    for (unsigned int y = 0; y < GRID_HEIGHT; y++) {
        for (unsigned int x = 0; x < GRID_WIDTH; x++) {
            unsigned int index = y * GRID_WIDTH + x;
            unsigned char c;
            if (grid[index] == ALIVE) {
                c = 'o';
            } else if (grid[index] == MUTATED) {
                c = 'x';
            } else {
                c = '.';
            }
            if (screen_index < SCREEN_SIZE) {
                screen[screen_index] = c;
                screen_index++;
            }
        }
        // Fill the remaining part of the screen row with spaces for alignment
        for (unsigned int x = GRID_WIDTH; x < SCREEN_WIDTH; x++) {
            if (screen_index < SCREEN_SIZE) {
                screen[screen_index] = ' ';
                screen_index++;
            }
        }
    }
    // Copy the screen buffer to the simulated memory starting at 0x8000
    for (unsigned int i = 0; i < SCREEN_SIZE; i++) {
        memory[i] = screen[i];
    }
}

unsigned int wrap_y(unsigned int y) {
    if (y >= GRID_HEIGHT) {
        return y - GRID_HEIGHT;
    }
    return y;
}

unsigned int count_neighbors(unsigned int index) {
    unsigned int count = 0;
    unsigned int x = index % GRID_WIDTH;
    unsigned int y = index / GRID_WIDTH;
    for (int i = 0; i < 3; i++) {
        for (int j = 0; j < 3; j++) {
            if (i == 1 && j == 1) continue;
            unsigned int nx = (x + i - 1 + GRID_WIDTH) & (GRID_WIDTH - 1);
            unsigned int ny = wrap_y(y + j - 1 + GRID_HEIGHT);
            unsigned int neighbor_index = ny * GRID_WIDTH + nx;
            if (grid[neighbor_index] == ALIVE || grid[neighbor_index] == MUTATED) {
                count++;
            }
        }
    }
    return count;
}

void apply_rules() {
    for (unsigned int i = 0; i < GRID_WIDTH * GRID_HEIGHT; i++) {
        unsigned int live_neighbors = count_neighbors(i);
        if (grid[i] == ALIVE || grid[i] == MUTATED) {
            basic_survival(grid, new_grid, i, live_neighbors);
            environmental_influence(new_grid, i);
            mutation(new_grid, i);
        } else {
            new_grid[i] = DEAD;
            reproduction(grid, new_grid, i, live_neighbors);
        }
    }
}

void update_grid() {
    for (unsigned int i = 0; i < GRID_WIDTH * GRID_HEIGHT; i++) {
        grid[i] = new_grid[i];
    }
}

void render_screen() {
    // Clear the screen buffer
    for (unsigned int i = 0; i < SCREEN_SIZE; i++) {
        screen[i] = ' ';
    }

    // Render the grid onto the screen buffer
    unsigned int grid_index = 0;
    unsigned int screen_index = 0;
    for (unsigned char y = 0; y < GRID_HEIGHT; y++) {
        for (unsigned char x = 0; x < GRID_WIDTH; x++) {
            if (grid[grid_index] == ALIVE) {
                screen[screen_index] = 'o';
            } else if (grid[grid_index] == MUTATED) {
                screen[screen_index] = 'x';
            } else {
                screen[screen_index] = '.';
            }
            grid_index++;
            screen_index++;
        }
        screen_index += 40-GRID_WIDTH;
    }

    // Copy the screen buffer to the simulated memory starting at 0x8000
    for (unsigned int i = 0; i < SCREEN_SIZE; i++) {
        memory[i] = screen[i];
    }
}

void main_loop() {
    for (unsigned int i = 0; i < 100; i++) {  // Run for 100 iterations
        apply_rules();
        update_grid();
        render_screen();
    }
}

int main() {
    initialize_grid();
    debug_print_grid(); // Print initial grid state for debugging
    main_loop();
    return 0;
}
