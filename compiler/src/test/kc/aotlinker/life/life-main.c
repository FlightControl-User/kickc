#pragma target(rt)

#include "deploy_model.h"
#include "life.t"
#include "life-seed.i"
#include "life-step.i"
#include "life-render.i"

unsigned char life_grid_a[GRID_SIZE];
unsigned char life_grid_b[GRID_SIZE];

void main() {
    life_seed_init(life_grid_a);
    life_step_n(life_grid_a, life_grid_b, LIFE_CYCLES);
    life_render_to_0400(life_grid_a);
}

