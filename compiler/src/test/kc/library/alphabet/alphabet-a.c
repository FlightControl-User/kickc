#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(letter_a)

char letter_a(char c) {
    return c+1;
}

