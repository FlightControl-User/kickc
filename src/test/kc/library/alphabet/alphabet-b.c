#include <alphabet-a.i>

#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(letter_b)

char letter_b(char c) {
    return letter_a(c)+1;
}
