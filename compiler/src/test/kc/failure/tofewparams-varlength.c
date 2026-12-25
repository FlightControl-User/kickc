#pragma target(rt)
// Reject printf() without its required format argument even though the function is variadic.

__intrinsic void printf(char* format, ...);

void main() {
    printf();
}
