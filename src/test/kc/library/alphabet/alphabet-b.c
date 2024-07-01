#include <alphabet-a.p>

#pragma calling(__varcall)
#pragma asm_library
#pragma asm_export(letter_b)

char letter_b(char c) {
    return letter_a(c)+1;
}