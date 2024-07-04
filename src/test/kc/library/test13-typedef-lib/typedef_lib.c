#pragma encoding(screencode_mixed)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(get)

#include "typedef_lib.h"

char* get(char n) {
    return soa.text[n];
}

