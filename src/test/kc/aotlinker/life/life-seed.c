#include "deploy_model.h"
#include "life.t"

#pragma lib_configure
#pragma lib_export(life_seed_init)

static unsigned int life_idx(unsigned char x, unsigned char y) {
    return ((unsigned int)y) * GRID_W + (unsigned int)x;
}

static void life_set(unsigned char* grid, unsigned char x, unsigned char y) {
    grid[life_idx(x, y)] = 1;
}

static void stamp_glider(unsigned char* grid, unsigned char x, unsigned char y) {
    life_set(grid, (unsigned char)(x + 1), y);
    life_set(grid, (unsigned char)(x + 2), (unsigned char)(y + 1));
    life_set(grid, x, (unsigned char)(y + 2));
    life_set(grid, (unsigned char)(x + 1), (unsigned char)(y + 2));
    life_set(grid, (unsigned char)(x + 2), (unsigned char)(y + 2));
}

static void stamp_blinker(unsigned char* grid, unsigned char x, unsigned char y) {
    life_set(grid, x, y);
    life_set(grid, (unsigned char)(x + 1), y);
    life_set(grid, (unsigned char)(x + 2), y);
}

void life_seed_init(unsigned char* grid) {
    unsigned int i;
    for(i = 0; i < GRID_SIZE; i++) {
        grid[i] = 0;
    }

    stamp_glider(grid, 2, 2);
    stamp_glider(grid, 15, 8);
    stamp_glider(grid, 30, 20);
    stamp_glider(grid, 50, 12);
    stamp_glider(grid, 62, 34);

    stamp_blinker(grid, 10, 40);
    stamp_blinker(grid, 22, 32);
    stamp_blinker(grid, 45, 6);
    stamp_blinker(grid, 70, 45);

    life_set(grid, 39, 24);
    life_set(grid, 40, 24);
    life_set(grid, 39, 25);
    life_set(grid, 40, 25);
}

