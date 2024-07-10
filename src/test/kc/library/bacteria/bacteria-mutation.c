#include "bacteria-typedefs.h"
#include <bacteria-rand.p>

#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(mutation)

void mutation(char* new_grid, unsigned int index) {
    if ((rand() & 7) == 0) {  // 1/8 chance for higher mutation rate
        new_grid[index] = MUTATED;
    }
}
