#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma asm_library

#pragma calling(__varcall)
#pragma asm_export(plus_min)

char plus(char a, char b) {
    return a+b;
}

char min(char a, char b) {
    return a-b;
}

char plus_min(char a, char p, char m) {
    char pr = plus(a,p);
    char mr = min(pr,m);
    return mr;
}
