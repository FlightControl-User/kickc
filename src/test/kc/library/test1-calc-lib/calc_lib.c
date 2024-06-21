/*
Generate a calculation library that can add and subtract 2 chars.
    - Both plus and min are exported functions within the .asm library.
    - Validate the resulting calc_lib.asm and calc_lib_asm.h files.

*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library("calc")

#pragma calling(__varcall)
#pragma asm_export(shift, min)
#pragma calling(__phicall)

__export unsigned long g = 5;

//unsigned long plus(unsigned long a, unsigned long b) {
//    return a+b;
//}

unsigned int min(unsigned int a, unsigned int b) {
    unsigned int r = a-b;
//    shift(5);
    return r;
}

void shift(unsigned char a) {
    g = a;
}