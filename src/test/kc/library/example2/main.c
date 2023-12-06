/* Compile with C64

   Here we use the calc.asm library functions.
   We also use the printf to nicely display the result and to document how the
   imported calc.asm library works and how it compiles with the main source.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// We include the calc_asm.h generated C function prototype file.
// This file contains the function prototypes for plus and min, which are
// contained in the calc.asm file in assembler.
#include "calc_asm.h"

// We include the C64 and printf stuff.
#include <c64.h>
#include <stdio.h>
#include <printf.h>

void main() {
    clrscr();
    printf("5 + 4 = %u\n", plus(5,4));
    printf("5 - 4 = %u\n", min(5,4));
}