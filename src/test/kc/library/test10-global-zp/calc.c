#pragma encoding(screencode_mixed)
#pragma var_model(zp)
#pragma struct_model(classic)

#pragma asm_library
#pragma calling(__varcall)

#pragma calling(__stackcall)
#pragma asm_export(cputc)

#pragma calling(__varcall)
#pragma asm_export(clrscr)
#pragma asm_export(gotoxy)
#pragma asm_export(wherex, wherey)
#pragma asm_export(screensize, screensizex, screensizey, cputln)
#pragma asm_export(cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor)
#pragma asm_export(kbhit, cursor, scroll, cscroll)
#pragma asm_export(screenlayer1, screenlayer2)
#pragma asm_export(cpeekc, cpeekcxy)
#pragma asm_export(plus)

#pragma calling(__phicall)

#include <conio.h>
#include <stdlib.h>
#include <printf.h>


__export char color = 10;

char plus(char a, char p) {
    char r = a + p;
    color = r;
    printf("color = %02u\n", r);
    return r;
}

