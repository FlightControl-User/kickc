
// Create an .asm library of imporant conio functions.
// Export to conio_var.asm

#pragma encoding(screencode_mixed)
#pragma var_model(mem)

// Declare this compilation to generate the conio_var_asm file!
#pragma asm_library

// Declare the procedures to be exported to the .asm libary with the indicated calling convention.
#pragma calling(__stackcall)
#pragma asm_export(__conio_lib_start)
#pragma asm_export(clrscr)
#pragma asm_export(gotoxy)
#pragma asm_export(wherex, wherey)
#pragma asm_export(screensize, screensizex, screensizey, cputln )
#pragma asm_export(cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma asm_export(kbhit, cursor, scroll )
#pragma asm_export(screenlayer1, screenlayer2)
#pragma asm_export(cpeekc, cpeekcxy, khbit)

#pragma asm_export(conio_cursor_x, conio_cursor_y, conio_line_text, conio_line_color)
#pragma asm_export(conio_textcolor, conio_display_cursor, conio_scroll_enable)

#pragma calling(__stackcall)
#pragma asm_export(cputc)

#pragma calling(__phicall)

// Allocate local procedure variables to memory.
#pragma var_model(zp)

#include <conio.h>


