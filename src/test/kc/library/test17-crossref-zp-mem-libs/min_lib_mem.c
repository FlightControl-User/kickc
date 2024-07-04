#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma lib_configure
#pragma calling(__varcall)

#include "plus.h"

char min(char a, char m) {
    char r = a - m;
    r = plus2(r, m);
    return r;
}

char min2(char a, char m) {
    char r = a - m;
    return r;
}

