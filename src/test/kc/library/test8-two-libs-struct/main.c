/* Here we use the calc.asm library functions.
   This is a minimal source compilation for asm debugging, to test the asm library functionality
   and compilation result.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// We include the calc_asm.h generated C function prototype file.
// This file contains the function prototypes for plus and min, which are
// contained in the calc.asm file in assembler.
#include <cx_asm.h>
#include <cy_asm.h>
#include <print_asm.h>

#include <stdio.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {

    clrscr();

    printf("x = %u\n", get_x(1));
    printf("y = %u\n", get_y(1));
}