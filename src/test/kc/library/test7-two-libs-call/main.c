#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <plus_asm.h>
#include <min_asm.h>
#include <print_asm.h>

#include <stdio.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    r = plus(r, 2);
    r = min(r, 1);

    printf("r = %u", r);
}
