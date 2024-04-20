#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <print_lib_asm.h>

#include <plus_lib_asm.h>
#include <min_lib_asm.h>

#include <printf.h>

__export volatile char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    clrscr();
    r = 10;
    r = plus(r, 2);
    r = min(r, 1);
    r = plus(r, 30);
    r = plus(r, 11);
    r = plus(r, min(r, 40));

    printf("main  r = %u\n", r);
}