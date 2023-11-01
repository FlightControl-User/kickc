// Tests printf function call rewriting
// Print a bunch of different stuff using printf

// Instead of using conio.c and conio.h, this code imports a
// conio (.asm) library, already pre-compiled.
// The functions to be declared external by the compiler
// are defined using the #pragma import directive.

#pragma import("conio", clrscr, gotoxy, wherex, wherey)
#pragma import("conio", screensize, screensizex, screensizey)
#pragma import("conio", cputc, cputln, cputcxy, cputs, cputsxy)
#pragma import("conio", textcolor, bgcolor, bordercolor, kbhit)
#pragma import("conio", cursor, scroll)
#pragma import("conio", screenlayer0, screenlayer1)
#pragma import("conio", cpeekc, cpeekcxy)



// Linkage
#pragma link("printf-library.ld")

#define __conio_lib__

extern __stackcall __library(conio) void clrscr(void);
extern __stackcall __library(conio) void gotoxy(unsigned char x, unsigned char y);
extern __stackcall __library(conio) unsigned char wherex(void);
extern __stackcall __library(conio) unsigned char wherey(void);
extern __stackcall __library(conio) void screensize(unsigned char* x, unsigned char* y);
extern __stackcall __library(conio) char screensizex();
extern __stackcall __library(conio) char screensizey();
extern __stackcall __library(conio) void cputc(char c);
extern __stackcall __library(conio) void cputln();
extern __stackcall __library(conio) void cputcxy(unsigned char x, unsigned char y, char c);
extern __stackcall __library(conio) void cputs(const char* s);
extern __stackcall __library(conio) void cputsxy(unsigned char x, unsigned char y, const char* s);
extern __stackcall __library(conio) unsigned char textcolor(unsigned char color);
extern __stackcall __library(conio) unsigned char bgcolor(unsigned char color);
extern __stackcall __library(conio) unsigned char bordercolor(unsigned char color);
extern __stackcall __library(conio) unsigned char kbhit (void);
extern __stackcall __library(conio) unsigned char cursor(unsigned char onoff);
extern __stackcall __library(conio) unsigned char scroll(unsigned char onoff);
extern __stackcall __library(conio) void screenlayer0();
extern __stackcall __library(conio) void screenlayer1();
extern __stackcall __library(conio) unsigned char cpeekc();
extern __stackcall __library(conio) unsigned char cpeekcxy(unsigned char x, unsigned char y);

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

#ifndef __INTELLISENSE__
__export char CONIO[] = kickasm(resource "./lib/conio.asm") {{
    #define __conio__
    #import "conio.asm"
}};
#endif