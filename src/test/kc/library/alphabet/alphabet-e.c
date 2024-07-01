#include <alphabet-d.p>

#pragma calling(__varcall)
#pragma asm_library
#pragma asm_export(letter_e)

char letter_e(char c) {
    return letter_d(c)+1;
}
