#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)

char min(char a, char m) {
    return min_internal(a, m);
}

char min_internal(char a, char m) {
    return min_internal2(a, m);
}

char min_internal2(char a, char m) {
    return a - m;
}
