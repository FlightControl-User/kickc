#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma asm_library("calc")

#pragma calling(__varcall)
#pragma asm_export(plus, min)

#pragma calling(__phicall)

unsigned char plus(unsigned char a, unsigned char b) {
    return a+b;
}

unsigned char min(unsigned char a, unsigned char b) {
    unsigned char r = a-b;
    return r;
}
