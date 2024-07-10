#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(letter_d)

char letter_a(char c) {
    return c+1;
}

char letter_b(char c) {
    return letter_a(c)+1;
}

char letter_c(char c) {
    return letter_b(c)+1;
}

char letter_d(char c) {
    return letter_c(c)+1;
}
