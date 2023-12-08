
// Create an .asm library of imporant conio functions.
// Export to conio_var.asm

#pragma link("conio.ld")

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Declare this compilation to generate the conio_var_asm file!
#pragma asm_library("conio_var")

// Declare the procedures to be exported to the .asm libary with the indicated calling convention.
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

// For the moment, allocate local procedure variables to memory.
#pragma var_model(local_mem)

#include <conio.h>
//#include <cx16-conio.h>

