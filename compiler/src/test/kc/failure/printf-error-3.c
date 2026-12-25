#pragma target(rt)
// Tests printf function call rewriting
// Reject an unnumbered placeholder after a numbered placeholder.

#include <printf.h>

void main() {
    printf("%1$d %d",1,1);
}

