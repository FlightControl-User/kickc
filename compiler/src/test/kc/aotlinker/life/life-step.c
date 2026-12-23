#include "deploy_model.h"
#include "life.t"
#include "life-neighbor.i"
#include "life-rule.i"

#pragma lib_configure
#pragma lib_export(life_step_once, life_step_n)

static unsigned int life_idx(unsigned char x, unsigned char y) {
    return ((unsigned int)y) * GRID_W + (unsigned int)x;
}

void life_step_once(const unsigned char* src, unsigned char* dst) {
    unsigned char y;
    for(y = 0; y < GRID_H; y++) {
        unsigned char x;
        for(x = 0; x < GRID_W; x++) {
            unsigned int idx = life_idx(x, y);
            unsigned char alive = src[idx] & 1;
            unsigned char neighbors = life_neighbor_count(src, x, y);
            dst[idx] = life_next_cell(alive, neighbors);
        }
    }
}

void life_step_n(unsigned char* grid_a, unsigned char* grid_b, unsigned char cycles) {
    unsigned char* src = grid_a;
    unsigned char* dst = grid_b;
    unsigned char step;

    for(step = 0; step < cycles; step++) {
        unsigned char* tmp;
        life_step_once(src, dst);
        tmp = src;
        src = dst;
        dst = tmp;
    }

    if(src != grid_a) {
        unsigned int i;
        for(i = 0; i < GRID_SIZE; i++) {
            grid_a[i] = src[i];
        }
    }
}

