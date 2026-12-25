#pragma target(rt)
// Check that a variable from a local header can be read and updated.

#include "lib.h"

char* const SCREEN = (char*)0x0400;

void main() {

    char i = 0;
    SCREEN[i++] = value;
    value = 'x';
    SCREEN[i++] = value;

}