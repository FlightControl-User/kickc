#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <cx_lib_asm.h>
#include <cy_lib_asm.h>
#include <print_lib_asm.h>

#include <stdio.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {

    clrscr();

    printf("x = %u\n", get_x(1));
    printf("y = %u\n", get_y(2));
}