#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)

#include "min.h"

// The plus functions

char plus(char a, char p) {
    char r = a + p;
    r = min2(r, p);
    return r;
}

char plus2(char a, char p) {
    char r = a + p;
    return r;
}
