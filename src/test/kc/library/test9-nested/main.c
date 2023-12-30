/* Here we use the calc.asm library functions.
   This is a minimal source compilation for asm debugging, to test the asm library functionality
   and compilation result.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <print_asm.h>

// We include the calc_asm.h generated C function prototype file.
// This file contains the function prototypes for plus and min, which are
// contained in the calc.asm file in assembler.
#include <plus_asm.h>
#include <min_asm.h>

#include <printf.h>

__export volatile char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    clrscr();
    r = 10;
    r = plus(r, 2);

    printf("main  r = %u\n", r);
    r = min(r, 1);
}