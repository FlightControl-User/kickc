#pragma encoding(screencode_mixed)

#pragma asm_library
#pragma calling(__varcall)
#pragma asm_export(get)

#include "typedef_lib.h"

char* get(char n) {
    return soa.text[n];
}

