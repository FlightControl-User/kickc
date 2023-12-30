// Testing two libraries with zero-page for parameters.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <print_asm.h>

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library
#pragma calling(__varcall)

#include <stdio.h>

// The plus functions

char plus(char a, char p) {
    char r = a + p;
    printf("plus  r = %u\n", r);
    return r;
}

