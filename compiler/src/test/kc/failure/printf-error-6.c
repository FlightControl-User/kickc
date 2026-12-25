#pragma target(rt)
// Tests printf function call rewriting
// Reject a format string whose %d has no corresponding argument.

#include <printf.h>

void main() {
    printf("%d");
}

