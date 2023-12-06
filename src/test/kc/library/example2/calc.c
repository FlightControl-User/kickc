/* Testing an export library calc.asm file generation.

   The result of this compile should result in:
     - A new calc.asm file created in the compiler output directory.
     - A new calc_asm.h file created in the compiler output directory.

   The verbose of the compile should show the following ZP configuration:
   ---
   zp[1]:002 (0x02) [ plus::$0 plus::return min::$0 min::return ]
   zp[1]:003 (0x03) [ min::a plus::a ]
   zp[1]:004 (0x04) [ min::b plus::b ]

   Maximum zeropage register consumed: 4 (0x4)
   ---

   The compile ensures that both plus and min are procedures are coalesced.
   But the parameters of plus and min are nicely allocated to other ZP.
   As plus and min contain atomic functionality, there is no nesting possible,
   so coalescing the ZP of these two functions make absolute sense.

*/

// A link file is still needed, but this must be eliminated.
#pragma link("calc.ld")

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library("calc")

// Register the exported procedures that should be included in the calc.asm export library.
#pragma asm_export("calc", __varcall, plus, min)

// The plus function.
char plus(char a, char b) {
    return a+b;
}

// The min function.
char min(char a, char b) {
    return a-b;
}


// Note that both functions stand on its own in this source, there is no main!
// Parameters a and b are taken into consideration when allocating the ZP!
