/* compile with C64 */

#pragma link("lib.ld")
#pragma encoding(screencode_mixed)
#pragma var_model(zp)
#pragma asm_library("lib")
#pragma asm_export("lib", __varcall, plus)

char plus(char a, char b) {
    return a+b;
}