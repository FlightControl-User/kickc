/*
Generate a calculation library that:

   - Defines an exported library function plus_min to do some calculation.
     This function parameters are allocated on zero-page, following the __varcall
     calling convention.

   - Define two internal functions plus and min.
     These functions are internally to the library, and therefore,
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
#pragma asm_export(plus_min)
#pragma calling(__phicall)

// Compiled using __varcall calling convention.
char plus_min(char a, char p, char m) {
    char pr = plus(a,p);
    char mr = min(pr,m);
    return mr;
}

// Compiled using __phicall calling convention.
char plus(char a, char b) {
    return a+b;
}

// Compiled using __phicall calling convention.
char min(char a, char b) {
    return a-b;
}

