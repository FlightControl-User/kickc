#include "bacteria-typedefs.h"

#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(basic_survival)

void basic_survival(char* grid, char* new_grid, unsigned int index, unsigned int live_neighbors) {
    if (live_neighbors < 2 || live_neighbors > 3) { // Standard Conway's Game of Life rules
        new_grid[index] = DEAD;
    } else {
        new_grid[index] = grid[index];
    }
}
