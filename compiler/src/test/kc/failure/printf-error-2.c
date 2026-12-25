#pragma target(rt)
// Tests printf function call rewriting
// Reject a numbered placeholder after an unnumbered placeholder.

#include <printf.h>

void main() {
    printf("%d %1$d",1,1);
}

