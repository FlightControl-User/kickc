#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <calc_asm.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    r = plus1(0);
    r = plus2(0);
    r = plus3(0);
    // r = plus4(r);
    // r = plus5(r);
}
