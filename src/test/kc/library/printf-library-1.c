// Tests printf function call rewriting
// Print a bunch of different stuff using printf

// Instead of using conio.c and conio.h, this code imports a
// conio (.asm) library, already pre-compiled.
// The sequent #include of <conio.h> is ignored, as the functions are declared as external.
// In this way, any external library function, even when it is part of the standard C libraries,
// is ignored and not compiled when declared as external.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)


#include "conio_var.h"

// Linkage
#pragma link("printf-library.ld")

#include <conio.h>
#include <cx16-conio.h>
#include <printf.h>

void main() {

    clrscr();

    char c = 'e';
    signed char sc = -12;
    unsigned char uc = 34;
    signed int si = -1234;
    unsigned int ui = 5678;
    signed long sl = -123456;
    unsigned long ul = 567890;

    gotoxy(10,2);
    // char
    printf("A char: %c\n", c);

    gotoxy(10,4);
    // pointer
    printf("A pointer: %p\n", &c);

    gotoxy(10,6);
    // percent sign
    printf("A percent: %%\n");

    gotoxy(10,8);
    // signed char
    printf("A signed char: %hhd\n", sc);

    gotoxy(10,10);
    // unsigned char
    printf("An unsigned char: %hhu\n", uc);

    gotoxy(50,2);
    // signed int
    printf("A signed int: %d\n", si);

    gotoxy(50,4);
    // unsigned int
    printf("An unsigned int: %u\n", ui);

    gotoxy(50,6);
    // signed long
    printf("A signed long: %ld\n", sl);

    gotoxy(50,8);
    // unsigned long
    printf("An unsigned long: %lu\n", ul);
    
}
