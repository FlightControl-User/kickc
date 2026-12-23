#include "deploy_model.h"

#pragma lib_configure
#pragma lib_export(life_next_cell)

unsigned char life_next_cell(unsigned char alive, unsigned char neighbors) {
    if(alive) {
        return (neighbors == 2 || neighbors == 3) ? 1 : 0;
    }
    return neighbors == 3 ? 1 : 0;
}

