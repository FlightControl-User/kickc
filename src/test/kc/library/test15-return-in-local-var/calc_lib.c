#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(plus, min, check)

char plus(char a, char b) {
    char plus_return = a+b;
    return plus_return;
}

char min(char a, char b) {
    char min_return = a-b;
    return min_return;
}
