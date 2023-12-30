/* Testing an export library calc.asm file generation.

   The result of this compile should result in:
     - A new calc.asm file created in the compiler output directory.
     - A new calc_asm.h file created in the compiler output directory.

   The compile ensures that the exported procedures are coalesced per procedure, but
   cross procedure there is overlap of ZP, so that the least zeropage is consumed by the library.
   Nested functions should have been taken into consideration during ZP allocation, and there
   should be no overlap of nested function parameters.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library

// Register the exported procedures that should be included in the calc.asm export library.
#pragma calling(__varcall)
#pragma asm_export(plus, min, check)

// The plus function.
char plus(char a, char b) {
    return a+b;
}

// The min function.
char min(char a, char b) {
    return a-b;
}

char check(char a, char b, char r) {
    if(a<r) {
        return a+r;
    } else {
        if(b<r) {
            return b+r;
        } else {
            if(a<b) {
                return r;
            } else {
                return a+b;
            }
        }
    }
}


// Note that both functions stand on its own in this source, there is no main!
// Parameters a and b are taken into consideration when allocating the ZP!
