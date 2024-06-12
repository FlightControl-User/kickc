/*
Generate a calculation library that can add and subtract 2 chars.
    - Both plus and min are exported functions within the .asm library.
    - Validate the resulting calc_lib.asm and calc_lib_asm.h files.

*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)
#pragma asm_export(plus, min)
#pragma calling(__phicall)

long plus(unsigned long a, unsigned long b) {
    return a+b;
}

char min(char a, char b) {
    return a-b;
}
