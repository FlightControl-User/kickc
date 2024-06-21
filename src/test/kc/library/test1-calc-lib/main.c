/* Use the calculation library.
   Compile first calc_lib.c.
   Validate the .asm library calc_lib.asm.
   Validate the main program using the functions of calc_lib.asm.
   Notice the function calls into the calc_lib .namespace of calc_lib.asm.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "calc.h"

__export unsigned long r;

void main() {
    r = 10;
//    r = plus(5,4);
    r = min(5,4);
    shift(r);
}