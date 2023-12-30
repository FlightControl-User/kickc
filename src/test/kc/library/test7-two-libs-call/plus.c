// Testing two libraries with zero-page for parameters.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library
#pragma calling(__varcall)

// The plus functions

char plus(char a, char p) {
    return a + p;
}

