// Tests printf function call rewriting
// Print a bunch of different stuff using printf

// Instead of using conio.c and conio.h, this code imports a
// conio (.asm) library, already pre-compiled.
// The functions, defined using the #pragma directive,
// are declared as external __stackcall by the compiler.
// So any function in your code using the conio functions will follow
// stack calling convention.
// In the ideal world, these functions should not be provided but
// linked by a "linker".


#pragma asm_import("lib/conio", clrscr, gotoxy, wherex, wherey)
#pragma asm_import("lib/conio", screensize, screensizex, screensizey)
#pragma asm_import("lib/conio", cputc, cputln, cputcxy, cputs, cputsxy)
#pragma asm_import("lib/conio", textcolor, bgcolor, bordercolor, kbhit)
#pragma asm_import("lib/conio", cursor, scroll)
#pragma asm_import("lib/conio", screenlayer0, screenlayer1)
#pragma asm_import("lib/conio", cpeekc, cpeekcxy)



// Linkage
#pragma link("printf-library.ld")

#include <conio.h>
#include <cx16-conio.h>
#include <printf.h>

void main() {
//    clrscr();
    char c = 'x';
    signed char sc = -12;
    unsigned char uc = 34;
    signed int si = -1234;
    unsigned int ui = 5678;
    signed long sl = -123456;
    unsigned long ul = 567890;

    // char
    printf("A char: %c\n", c);
    // pointer
    printf("A pointer: %p\n", &c);
    // percent sign
    printf("A percent: %%\n");
    // signed char
    printf("A signed char: %hhd\n", sc);
    // unsigned char
    printf("An unsigned char: %hhu\n", uc);
    // signed int
    printf("A signed int: %d\n", si);
    // unsigned int
    printf("An unsigned int: %u\n", ui);
    // signed long
    printf("A signed long: %ld\n", sl);
    // unsigned long
    printf("An unsigned long: %lu\n", ul);
    
}
