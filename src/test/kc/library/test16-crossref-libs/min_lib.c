#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)

extern __varcall __asm_import("plus_lib") __zp char plus(__zp char a, __zp char p);
extern __varcall __asm_import("plus_lib") __zp char plus2(__zp char a, __zp char p);

//#include <plus_lib_asm.h>

char min(char a, char m) {
    char r = a - m;
    r = plus2(r, m);
    return r;
}

char min2(char a, char m) {
    char r = a - m;
    return r;
}

