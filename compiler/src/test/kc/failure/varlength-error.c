#pragma target(rt)
// Reject a parameter after the ellipsis in a variadic declaration.

__intrinsic void printf(char* format, ..., int x);

void main() {
    printf("c", 1, 2, 3);
}
