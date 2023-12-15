
// Create an .asm library of imporant conio functions.
// Export to conio_var.asm

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Declare this compilation to generate the conio_var_asm file!
#pragma asm_library

// Declare the procedures to be exported to the .asm libary with the indicated calling convention.
#pragma calling(__varcall)
#pragma asm_export(__conio_var_start, conio_x16_init)
#pragma asm_export(clrscr)
#pragma asm_export(gotoxy)
#pragma asm_export(wherex, wherey)
#pragma asm_export(screensize, screensizex, screensizey, cputln )
#pragma asm_export(cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma asm_export(kbhit, cursor, scroll )
#pragma asm_export(screenlayer1, screenlayer2)
#pragma asm_export(cpeekc, cpeekcxy)

#pragma calling(__stackcall)
#pragma asm_export(cputc )

#pragma calling(__phicall)

// Allocate local procedure variables to memory.
#pragma var_model(zp)

#include <conio.h>
//#include <cx16-conio.h>

