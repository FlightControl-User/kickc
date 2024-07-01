#include "bacteria.t"
#include <bacteria-rand.p>

#pragma calling(__varcall)
#pragma asm_library
#pragma asm_export(mutation)

void mutation(char* new_grid, unsigned int index) {
    if ((rand() & 7) == 0) {  // 1/8 chance for higher mutation rate
        new_grid[index] = MUTATED;
    }
}
