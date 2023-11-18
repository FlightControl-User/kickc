// Tests printf function call rewriting
// Print a bunch of different stuff using printf

// Instead of using conio.c and conio.h, this code imports a
// conio (.asm) library, already pre-compiled.
// The functions, defined using the #pragma directive,
// are declared as external __varcall by the compiler.
// So any function in your code using the conio functions will follow
// stack calling convention.
// In the ideal world, these functions should not be provided but
// linked by a "linker".

#pragma encoding(screencode_mixed)
#pragma var_model(zp)


#pragma asm_import("conio_var", __varcall, __conio_var_start, conio_x16_init, clrscr, gotoxy)
#pragma asm_import("conio_var", __varcall, wherex, wherey)
#pragma asm_import("conio_var", __varcall, screensize, screensizex, screensizey)
#pragma asm_import("conio_var", __stackcall, cputc )
#pragma asm_import("conio_var", __varcall, cputln, cputcxy, cputs, cputsxy)
#pragma asm_import("conio_var", __varcall, textcolor, bgcolor, bordercolor, kbhit)
#pragma asm_import("conio_var", __varcall, cursor, scroll)
#pragma asm_import("conio_var", __varcall, screenlayer0, screenlayer1)
//#pragma asm_import("conio_var", __varcall, cpeekc, cpeekcxy)

extern void __conio_var_start();
extern void conio_x16_init();
extern void clrscr();
extern void gotoxy(__zp(2) char x, __zp(5) char y);
extern __zp($b) char wherex();
extern __zp(8) char wherey();
extern void screensize(__zp(6) char *x, __zp($e) char *y);
extern __zp(5) char screensizex();
extern __zp(2) char screensizey();
extern void cputln();
extern void cputc(__zp(8) char c);
extern void cputcxy(__zp(2) char x, __zp(5) char y, __zp(3) char c);
extern void cputs(__zp($c) const char *s);
extern void cputsxy(__zp(2) char x, __zp(5) char y, __zp($e) const char *s);
extern __zp(8) char textcolor(__zp(2) char color);
extern __zp(8) char bgcolor(__zp(2) char color);
extern __zp(8) char bordercolor(__zp(3) char color);
extern char kbhit();
extern __zp(8) char cursor(__zp(2) char onoff);
extern __zp(5) char scroll(__zp(3) char onoff);
extern void screenlayer1();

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
