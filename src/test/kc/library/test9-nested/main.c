#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <print_asm.h>

#include <plus_asm.h>
#include <min_asm.h>

#include <printf.h>

__export volatile char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    clrscr();
    r = 10;
    r = plus(r, 2);

    printf("main  r = %u\n", r);
    r = min(r, 1);
}