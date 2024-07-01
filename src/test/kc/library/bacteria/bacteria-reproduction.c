#include "bacteria.t"

#pragma calling(__varcall)
#pragma asm_library
#pragma asm_export(reproduction)

void reproduction(char* grid, char* new_grid, unsigned int index, unsigned int live_neighbors) {
    if (grid[index] == DEAD && live_neighbors == 3) {
        new_grid[index] = ALIVE;
    }
}
