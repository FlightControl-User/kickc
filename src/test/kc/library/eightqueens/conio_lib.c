
// Create a library of imporant conio functions.
// Export to conio_var.asm

#include "deploy_model.h"
#pragma struct_model(classic) // This is important or kickc messes up the parameters ...
#pragma lib_configure

// Declare the procedures to be exported to the libary with the indicated calling convention.
#pragma lib_export(__conio_lib_start)
#pragma lib_export(conio_c64_init)
#pragma lib_export(clrscr)
#pragma lib_export(gotoxy)
#pragma lib_export(wherex, wherey)
#pragma lib_export(screensize, screensizex, screensizey, cputln )
#pragma lib_export(cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma lib_export(kbhit, cursor, scroll )
#pragma lib_export(screenlayer1, screenlayer2)
#pragma lib_export(cpeekc, cpeekcxy, khbit)

#pragma lib_export(conio_cursor_x, conio_cursor_y, conio_line_text, conio_line_color)
#pragma lib_export(conio_textcolor, conio_display_cursor, conio_scroll_enable)

#pragma calling(__stackcall)

#pragma lib_export(__stackcall, cputc)

#pragma calling(__phicall)

#include <conio.h>


