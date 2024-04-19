#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <plus_lib_asm.h>
#include <min_lib_asm.h>
#include <print_lib_asm.h>

#include <stdio.h>

char r = 3;

void main() {
    r = plus(r, 2);
    r = min(r, 1);

    clrscr();
    printf("r = %u", r);
}
