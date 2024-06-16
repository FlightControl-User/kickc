#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)

extern __varcall __asm_import("min_lib") __zp char min(__zp char a, __zp char m);
extern __varcall __asm_import("min_lib") __zp char min2(__zp char a, __zp char m);

//#include <min_lib_asm.h>

// The plus functions

char plus(char a, char p) {
    char r = a + p;
    r = min2(r, p);
    return r;
}

char plus2(char a, char p) {
    char r = a + p;
    return r;
}
