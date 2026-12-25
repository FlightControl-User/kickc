#pragma target(rt)
// Test atoi()

#include <stdlib.h>
#include <stdio.h>
#include <conio.h>

void main() {
    clrscr();
    printf("%d\n", atoi("1234"));
    printf("%d\n", atoi("-5678"));
}
