#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "print.h"
#include "min.h"
#include "plus.h"
#include <stdio.h>

__export char r = 4;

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

