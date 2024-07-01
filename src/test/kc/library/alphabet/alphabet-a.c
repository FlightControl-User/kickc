#pragma calling(__varcall)
#pragma asm_library
#pragma asm_export(letter_a)

char letter_a(char c) {
    return c+1;
}

