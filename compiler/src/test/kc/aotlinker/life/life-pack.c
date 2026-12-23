#include "deploy_model.h"
#include "life.t"

#pragma lib_configure
#pragma lib_export(life_quad_nibble)

static unsigned int life_idx(unsigned char x, unsigned char y) {
    return ((unsigned int)y) * GRID_W + (unsigned int)x;
}

static unsigned char life_get(const unsigned char* grid, unsigned char x, unsigned char y) {
    return grid[life_idx(x, y)] & 1;
}

unsigned char life_quad_nibble(const unsigned char* grid, unsigned char cx, unsigned char cy) {
    unsigned char x = (unsigned char)(cx << 1);
    unsigned char y = (unsigned char)(cy << 1);

    unsigned char tl = life_get(grid, x, y);
    unsigned char tr = life_get(grid, (unsigned char)(x + 1), y);
    unsigned char bl = life_get(grid, x, (unsigned char)(y + 1));
    unsigned char br = life_get(grid, (unsigned char)(x + 1), (unsigned char)(y + 1));

    return (unsigned char)(tl | (tr << 1) | (bl << 2) | (br << 3));
}

