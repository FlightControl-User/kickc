#pragma target(rt)

#include "bacteria-typedefs.h"

// Define the memory array starting at 0x8000
unsigned char *memory = (unsigned char *)SCREEN_START;

unsigned char grid[GRID_WIDTH * GRID_HEIGHT];
unsigned char new_grid[GRID_WIDTH * GRID_HEIGHT];
unsigned char screen[SCREEN_SIZE];

unsigned int seed = 12345; // Seed for our pseudo-random number generator

// Simple Xorshift pseudo-random number generator
unsigned int rand() {
    seed ^= seed << 13;
    seed ^= seed >> 17;
    seed ^= seed << 5;
    return seed;
}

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
                c = 'O';
            } else if (grid[index] == MUTATED) {
                c = 'X';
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

void basic_survival(unsigned int index, unsigned int live_neighbors) {
    if (live_neighbors < 2 || live_neighbors > 3) { // Standard Conway's Game of Life rules
        new_grid[index] = DEAD;
    } else {
        new_grid[index] = grid[index];
    }
}

void environmental_influence(unsigned int index) {
    if ((rand() & 3) == 0) {  // 1/4 chance, increasing environmental death probability
        new_grid[index] = DEAD;
    }
}

void mutation(unsigned int index) {
    if ((rand() & 7) == 0) {  // 1/8 chance for higher mutation rate
        new_grid[index] = MUTATED;
    }
}

void reproduction(unsigned int index, unsigned int live_neighbors) {
    if (grid[index] == DEAD && live_neighbors == 3) {
        new_grid[index] = ALIVE;
    }
}

void apply_rules() {
    for (unsigned int i = 0; i < GRID_WIDTH * GRID_HEIGHT; i++) {
        unsigned int live_neighbors = count_neighbors(i);
        if (grid[i] == ALIVE || grid[i] == MUTATED) {
            basic_survival(i, live_neighbors);
            environmental_influence(i);
            mutation(i);
        } else {
            new_grid[i] = DEAD;
            reproduction(i, live_neighbors);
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
    for (unsigned int y = 0; y < GRID_HEIGHT; y++) {
        for (unsigned int x = 0; x < GRID_WIDTH; x++) {
            unsigned int grid_index = y * GRID_WIDTH + x;
            unsigned int screen_index = y * SCREEN_WIDTH + x;
            if (grid[grid_index] == ALIVE) {
                screen[screen_index] = 'O';
            } else if (grid[grid_index] == MUTATED) {
                screen[screen_index] = 'X';
            } else {
                screen[screen_index] = '.';
            }
        }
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
