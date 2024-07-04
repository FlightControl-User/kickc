#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)

#include "plus.h"

char min(char a, char m) {
    char r = a - m;
    r = plus(r, m);
    return r;
}


