#pragma target(rt)
// Reject a definition of f() whose return type conflicts with its declaration.

char f(char a);

int f(char a) {
    return a+1;
}

void main() {
    int * const SCREEN = (char*)0x0400;
    SCREEN[0] = f('a');
    SCREEN[1] = f('b');
}

