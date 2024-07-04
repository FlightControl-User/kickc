
// Create a library of important conio functions.

#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma lib_configure

#pragma calling(__stackcall)
#pragma lib_export(cputc)

#pragma calling(__stackcall)
#pragma lib_export(__conio_lib_start, conio_x16_init)
#pragma lib_export(clrscr)
#pragma lib_export(gotoxy)
#pragma lib_export(wherex, wherey)
#pragma lib_export(screensize, screensizex, screensizey, cputln)
#pragma lib_export(cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor)
#pragma lib_export(kbhit, cursor, scroll)
#pragma lib_export(screenlayer1, screenlayer2)
#pragma lib_export(cpeekc, cpeekcxy)

#pragma lib_export(conio_cursor_x, conio_cursor_y, conio_line_text, conio_line_color)
#pragma lib_export(conio_textcolor, conio_display_cursor, conio_scroll_enable)

#pragma calling(__phicall)

#include <conio.h>

