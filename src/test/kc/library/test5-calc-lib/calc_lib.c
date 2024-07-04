/*
Generate a calculation library that is implemented through zero-page allocation:

    - No function is exported using #pragma lib_export, so ALL functions are
      exported in the library!

    - The 3 exported functions do some calculations.
      The function parameters are allocated on zero-page, following the __varcall
      calling convention.

   - Validate the resulting calc_lib.a and calc_lib.p files.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(plus1, plus2, plus3)
#pragma calling(__phicall)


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
