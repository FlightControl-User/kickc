#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <print_lib_asm.h>

#pragma asm_library
#pragma calling(__varcall)

#include <stdio.h>

char min(char a, char m) {
    char r = a - m;
    printf("min   r = %u\n", r);
    return r;
}

