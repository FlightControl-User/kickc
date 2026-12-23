#include <alphabet-a.i>
#include <alphabet-b.i>

#pragma calling(__varcall)
#pragma lib_configure
#pragma lib_export(letter_c)

char letter_c(char c) {
    return letter_b(c)+1;
}
