
#pragma link("conio.ld")
#pragma encoding(screencode_mixed)
#pragma var_model(zp)
#pragma asm_library("conio_var")
#pragma asm_export("conio_var", __varcall, __conio_var_start, conio_x16_init)
#pragma asm_export("conio_var", __varcall, clrscr)
#pragma asm_export("conio_var", __varcall, gotoxy)
#pragma asm_export("conio_var", __varcall, wherex, wherey)
#pragma asm_export("conio_var", __varcall, screensize, screensizex, screensizey, cputln )
#pragma asm_export("conio_var", __stackcall, cputc )
#pragma asm_export("conio_var", __varcall, cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma asm_export("conio_var", __varcall, kbhit, cursor, scroll )
#pragma asm_export("conio_var", __varcall, screenlayer1, screenlayer2)
#pragma asm_export("conio_var", __varcall, cpeekc, cpeekcxy)



#pragma zp_reserve(0x80..0xFF)

#pragma code_seg(CodeConIO)
#pragma data_seg(DataConIO)

//#include "conio-test.h"

#include <conio.h>
#include <cx16-conio.h>
