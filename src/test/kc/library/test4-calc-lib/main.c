#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc_lib_asm.h"

#include <stdio.h>
#include <printf.h>

char r;

void main() {
    clrscr();
    r = plus_min(5,4,1);
    printf("5 + 4 - 1 = %u\n", r);
    r = plus_min(4,2,3);
    printf("4 + 2 - 3 = %u\n", r);
}
