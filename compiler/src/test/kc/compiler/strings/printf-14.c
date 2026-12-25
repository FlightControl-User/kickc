#pragma target(rt)
// Tests printf function call rewriting
// Print a char using %u

#include <printf.h>
#include <conio.h>

void main() {
    clrscr();

    char c = 7;
    printf("%u", c);

}
