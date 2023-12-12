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
#pragma calling(__varcall)

// For the moment, allocated local procedure variables to memory.
#pragma var_model(local_mem)

// The plus functions

char plus1(char d) {
    d = d + 1;
    return d;
}

char plus2(char d) {
  d = d + 2;
    return plus1(d);
}

char plus3(char d) {
    d = d + 3;
    return plus2(d);
}

// char plus4(char d) {
//     return d+4;
// }

// char plus5(char d) {
//     return d+5;
// }


// Note that both functions stand on its own in this source, there is no main!
// Parameters a and b are taken into consideration when allocating the ZP!
