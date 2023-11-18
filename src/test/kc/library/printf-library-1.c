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


#pragma asm_import("conio_var", __varcall, conio_x16_init, clrscr, gotoxy)
#pragma asm_import("conio_var", __varcall, wherex, wherey)
#pragma asm_import("conio_var", __varcall, screensize, screensizex, screensizey)
#pragma asm_import("conio_var", __stackcall, cputc )
#pragma asm_import("conio_var", __varcall, cputln, cputcxy, cputs, cputsxy)
#pragma asm_import("conio_var", __varcall, textcolor, bgcolor, bordercolor, kbhit)
#pragma asm_import("conio_var", __varcall, cursor, scroll)
#pragma asm_import("conio_var", __varcall, screenlayer0, screenlayer1)
//#pragma asm_import("conio_var", __varcall, cpeekc, cpeekcxy)

// void __start()
extern void conio_x16_init();
extern void clrscr();
extern void gotoxy(__zp($d) char x, __zp(2) char y);
extern __zp(4) char wherex();
extern __zp(3) char wherey();
extern void screensize(__zp(8) char *x, __zp($10) char *y);
extern __zp($d) char screensizex();
extern __zp(2) char screensizey();
extern void cputln();
extern void cputc(__zp($a) char c);
extern void cputcxy(__zp($d) char x, __zp(2) char y, __zp(7) char c);
extern void cputs(__zp($e) const char *s);
extern void cputsxy(__zp($d) char x, __zp(2) char y, __zp($10) const char *s);
extern __zp(2) char textcolor(__zp(6) char color);
extern __zp(2) char bgcolor(__zp(3) char color);
extern __zp(4) char bordercolor(__zp(3) char color);
extern char kbhit();
extern __zp(4) char cursor(__zp(5) char onoff);
extern __zp($d) char scroll(__zp(5) char onoff);
extern void screenlayer1();


// Linkage
#pragma link("printf-library.ld")

#include <conio.h>
#include <cx16-conio.h>
#include <printf.h>

void main() {

    asm { jsr conio_var.__start }

    textcolor(WHITE);
    bgcolor(GREEN);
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
