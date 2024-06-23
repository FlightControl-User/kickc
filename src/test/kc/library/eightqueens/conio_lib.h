#pragma asm_import("conio_var", __varcall, clrscr, gotoxy, wherex, wherey)
#pragma asm_import("conio_var", __varcall, screensize, screensizex, screensizey, cputln )
#pragma asm_import("conio_var", __varcall, cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma asm_import("conio_var", __varcall, kbhit, cursor, scroll )
#pragma asm_import("conio_var", __varcall, screenlayer1, screenlayer2)
#pragma asm_import("conio_var", __varcall, cpeekc, cpeekcxy, kbhit)

#pragma asm_import("conio_var", __stackcall, cputc)

#include <conio.h>
