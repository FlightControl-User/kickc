#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)

#include "min.h"

// The plus functions

char plus(char a, char p) {
    char r = a + p;
    r = min(r, p);
    return r;
}
