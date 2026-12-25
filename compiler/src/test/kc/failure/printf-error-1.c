#pragma target(rt)
// Tests printf function call rewriting
// Reject an intrinsic printf call when the required output helper is missing.

__intrinsic void printf(char* format, ...);

void main() {
    printf("Hello World!");
}

