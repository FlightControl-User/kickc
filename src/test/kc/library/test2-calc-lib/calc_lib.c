/*
Generate a calculation library that:

   - Add and subtract 2 chars, using the functions plus and min.
     These functions are exported and are called through zero-page.
     The compiler automatically compiles exported functions using the __varcall
     calling convention.

   - Multiply a char by 2, through the multiply function.
     The multiply function is internally to the library, and therefore,
     will be optimized following the current calling convention.
     Internal functions following the __phicall calling convention,
     when compiled with uplift, the parameters to this function will be
     uplifted to A, X or Y registers, including local variables etc.

   - Validate the resulting calc_lib.asm and calc_lib_asm.h files.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)
#pragma asm_export(plus, min)
#pragma calling(__phicall)

// Compiled using __varcall calling convention.
char plus(char a, char b) {
   char d = multiply(a);
   return a + b + d;
}

// Compiled using __varcall calling convention.
char min(char a, char b) {
   return a - b; 
}

// Compiled using __phicall calling convention.
char multiply(char d) {
   return d * 2;
}

