#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <cx_lib.p>
#include <cy_lib.p>
#include <print_lib.p>

#include <stdio.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {

    clrscr();

    printf("x = %u\n", get_x(1));
    printf("y = %u\n", get_y(2));
}