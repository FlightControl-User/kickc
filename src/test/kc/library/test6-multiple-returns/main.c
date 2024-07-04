#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc_lib.p"

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    r = 10;
    r = plus(5,4);
    r = min(5,4);
}
