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

char min(char a, char m) {
    char r = a - m;
    printf("min   r = %u\n", r);
    return r;
}

