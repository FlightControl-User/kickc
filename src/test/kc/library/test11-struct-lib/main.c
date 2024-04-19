#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "struct_lib_types.h"

#include <struct_lib_asm.h>
#include <print_lib_asm.h>

#include <stdio.h>

void main() {

    clrscr();

    struct data data1 = {1,2,3};
    struct data data2 = {10,20,30};

    printf("x = %u\n", get_f1(&data1));
    printf("y = %u\n", get_f2(&data2));
}
