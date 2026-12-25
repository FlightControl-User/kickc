#pragma target(rt)
// Tests printf function call rewriting
// A few strings with newlines

#include <printf.h>
#include <conio.h>

void main() {
    clrscr();
    printf("Lone 1\n");
    printf("Lone 2\n");
}
