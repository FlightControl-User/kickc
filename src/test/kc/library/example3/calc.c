/* Testing an export library calc.asm file generation.

   The result of this compile should result in:
     - A new calc.asm file created in the compiler output directory.
     - A new calc_asm.h file created in the compiler output directory.

   The compile ensures that the exported procedures are coalesced per procedure, but
   cross procedure there is overlap of ZP, so that the least zeropage is consumed by the library.
   Nested functions should have been taken into consideration during ZP allocation, and there
   should be no overlap of nested function parameters.

*/


// A link file is still needed, but this must be eliminated.
#pragma link("calc.ld")

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library("calc")

// For the moment, allocated local procedure variables to memory.
#pragma var_model(local_mem)

// Register the exported procedures that should be included in the calc.asm export library.
#pragma asm_export("calc", __varcall, plus, min, plus_min)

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


// Note that both functions stand on its own in this source, there is no main!
// Parameters a and b are taken into consideration when allocating the ZP!
