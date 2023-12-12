/* Here we use the calc.asm library functions.
   This is a minimal source compilation for asm debugging, to test the asm library functionality
   and compilation result.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// We include the calc_asm.h generated C function prototype file.
// This file contains the function prototypes for plus and min, which are
// contained in the calc.asm file in assembler.
 #include "calc_asm.h"

// We include the C64 and printf stuff.

__export char r;

// Note that both functions stand on its own in this source, there is no main!
// Parameters a and b are taken into consideration when allocating the ZP!

void main() {
    r = plus_min(5,4,1);
    r = plus_min(r,4,1);
}