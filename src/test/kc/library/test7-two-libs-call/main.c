/* Here we use the calc.asm library functions.
   This is a minimal source compilation for asm debugging, to test the asm library functionality
   and compilation result.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// We include the calc_asm.h generated C function prototype file.
// This file contains the function prototypes for plus and min, which are
// contained in the calc.asm file in assembler.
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