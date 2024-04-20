#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc_lib_asm.h"

#include <stdio.h>
#include <printf.h>

void main() {
    clrscr();
    printf("5 + 4 = %u\n", plus(5,4));
    printf("5 - 4 = %u\n", min(5,4));
}