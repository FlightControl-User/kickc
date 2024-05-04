#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#include "calc_lib_asm.h"

void calc(char r, char p) {

    *(char*)(0x0400+p) = r;

}

void main() {

    char r = plus(1,2); // C
    char e = plus(2,3); // E
    char f = min(6,4); // B
    char g = plus(0,1); // A

    calc(r, 0);
    calc(e, 2);
    calc(f, 4);
    calc(g, 6);
    calc(e, 8);

}
