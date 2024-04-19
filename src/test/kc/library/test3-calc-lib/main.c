#pragma encoding(screencode_mixed)
#pragma var_model(zp)

 #include "calc_lib_asm.h"

__export char r;

void main() {
    r = plus_min(5,4,1);
    r = plus_min(r,4,1);
}