#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#include "calc_lib_asm.h"

void calc(unsigned char a, unsigned char b, unsigned char p) {

    unsigned char r = plus(a,b);

    *(char*)(0x0400+p) = r;

}

void main() {
    calc(1,2,0);
}
