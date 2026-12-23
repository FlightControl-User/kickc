#include "deploy_model.h"
#include "life.t"

#pragma lib_configure
#pragma lib_export(life_neighbor_count)

static unsigned int life_idx(unsigned char x, unsigned char y) {
    return ((unsigned int)y) * GRID_W + (unsigned int)x;
}

static unsigned char wrap_prev_x(unsigned char x) {
    return x == 0 ? (GRID_W - 1) : (unsigned char)(x - 1);
}

static unsigned char wrap_next_x(unsigned char x) {
    return x == (GRID_W - 1) ? 0 : (unsigned char)(x + 1);
}

static unsigned char wrap_prev_y(unsigned char y) {
    return y == 0 ? (GRID_H - 1) : (unsigned char)(y - 1);
}

static unsigned char wrap_next_y(unsigned char y) {
    return y == (GRID_H - 1) ? 0 : (unsigned char)(y + 1);
}

static unsigned char life_get(const unsigned char* grid, unsigned char x, unsigned char y) {
    return grid[life_idx(x, y)] & 1;
}

unsigned char life_neighbor_count(const unsigned char* grid, unsigned char x, unsigned char y) {
    unsigned char xm = wrap_prev_x(x);
    unsigned char xp = wrap_next_x(x);
    unsigned char ym = wrap_prev_y(y);
    unsigned char yp = wrap_next_y(y);

    unsigned char n = 0;
    n += life_get(grid, xm, ym);
    n += life_get(grid, x, ym);
    n += life_get(grid, xp, ym);
    n += life_get(grid, xm, y);
    n += life_get(grid, xp, y);
    n += life_get(grid, xm, yp);
    n += life_get(grid, x, yp);
    n += life_get(grid, xp, yp);
    return n;
}

