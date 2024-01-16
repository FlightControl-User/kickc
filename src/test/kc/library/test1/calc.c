#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library

#pragma calling(__varcall)
#pragma asm_export(plus, min)

char plus(char a, char b) {
    return a+b;
}

char min(char a, char b) {
    return a-b;
}
