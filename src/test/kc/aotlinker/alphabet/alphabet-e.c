#include "alphabet-d.i"

#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(letter_e)

char letter_e(char c) {
    return letter_d(c)+1;
}
