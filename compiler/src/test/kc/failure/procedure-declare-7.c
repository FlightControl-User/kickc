#pragma target(rt)
// Reject conflicting return types in two declarations of f().

char f(char a);

int f(char a);

void main() {
    char * const SCREEN = (char*)0x0400;
    SCREEN[0] = f('a');
    SCREEN[1] = f('b');
}

char f(char a) {
    return a+1;
}


