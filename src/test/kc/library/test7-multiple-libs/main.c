#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <plus_lib_asm.h>
#include <min_lib_asm.h>
#include <print_lib_asm.h>

#include <stdio.h>

char r = 4;

void main() {
    clrscr();
    r = plus(r, 2);
    r = min(r, 1);

    char r2 = 200;
    char r3 = 120;

    printf("r: %u\n", r);
    printf("r2: %u\n", r2);
    printf("r3: %u\n", r3);

    for(unsigned char t=64;t<64+26;t++) {
        printf("%c", t);
    }
}

