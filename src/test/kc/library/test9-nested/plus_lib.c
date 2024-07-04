#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <print_lib.p>

#pragma lib_configure
#pragma calling(__varcall)

#include <stdio.h>

char plus(char a, char p) {
    char r = a + p;
    printf("plus  r = %u\n", r);
    return r;
}

