#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "min.h"
#include "plus.h"
#include "plus2.h"
//#include <print_lib_asm.h>

__export unsigned long r2 = 0;

//#include <stdio.h>
unsigned long test(unsigned long t) {
    return t-1;
}

void main() {

//    clrscr();
    char r = 4;
    r = plus(r, 2);
    r = min(r, 1);
    r2 = test(r);
    r2 = plus2(r2, 1);

//    char r2 = 200;
//    char r3 = 120;

//    printf("r: %u\n", r);
//    printf("r2: %u\n", r2);
//    printf("r3: %u\n", r3);

//    for(unsigned char t=64;t<64+26;t++) {
//        printf("%c", t);
//    }
}

