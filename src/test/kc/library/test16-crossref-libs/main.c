#pragma encoding(screencode_mixed)
#pragma var_model(zp)

extern __varcall __asm_import("plus_lib") __zp char plus(__zp char a, __zp char p);
extern __varcall __asm_import("min_lib") __zp char min(__zp char a, __zp char m);

#include <print_lib_asm.h>

#include <stdio.h>

char r = 4;

void main() {
    clrscr();
    r = plus(r, 2);
    printf("r: %u\n", r);
    r = min(r, 1);
    printf("r: %u\n", r);

    char r2 = 200;
    char r3 = 120;

    printf("r2: %u\n", r2);
    printf("r3: %u\n", r3);

    for(unsigned char t=64;t<64+26;t++) {
        printf("%c", t);
    }
}

