#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "min.h"
#include "plus.h"
#include "plus2.h"

__export unsigned int r2 = 0;

unsigned int test(unsigned int t) {
    return t-1;
}

void main() {

    char r = 5;

    unsigned int* screen = (unsigned int*)$400;

    unsigned long* screenlong = (unsigned long*)$400;

    screen[0] = plus(r,2);
    screen[2] = min(r,1);
    screen[4] = test(r);
    screenlong[8] = plus2(r, 1, 1, 1, 1, 1);

}

