#include "bacteria-typedefs.h"
#include <bacteria-rand.p>

#pragma lib_configure
#pragma lib_export(environmental_influence)

void environmental_influence(char* new_grid, unsigned int index) {
    if ((rand() & 3) == 0) {  // 1/4 chance, increasing environmental death probability
        new_grid[index] = DEAD;
    }
}
