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
// #include "calc_asm.h"

// We include the C64 and printf stuff.

__export char r;

// The plus function.
char plus(char a, char b) {
    return a+b;
}

// The min function.
char min(char a, char b) {
    return a-b;
}

char plus_min(char a, char p, char m) {
    char pr = plus(a,p);
    char mr = min(pr,m);
    return mr;
}

char* x = (char*)(0x400);
char* y = (char*)(0x401);
char* z = (char*)(0x402);

// Note that both functions stand on its own in this source, there is no main!
// Parameters a and b are taken into consideration when allocating the ZP!

void main() {
    *x = 5;
    *y = 4;
    *z = 1;
    r = plus_min(*x,*y,*z);
    r = plus_min(r,*y,*z);
//    r = plus_min(5,4,1);
//    r = plus_min(r,4,1);
}