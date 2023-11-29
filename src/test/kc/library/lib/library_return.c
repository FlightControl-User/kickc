
#pragma link("library.ld")
#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library("library_return")
#pragma asm_export("library_return", __varcall, return_1)
#pragma asm_export("library_return", __stackcall, return_2)

#pragma zp_reserve(0x80..0xFF)

char return_1(char num) {
    return num+1;
}

char return_2(char num) {
    return num+2;
}

