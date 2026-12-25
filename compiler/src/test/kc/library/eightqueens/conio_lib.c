#pragma target(c64)

// Export the C64 console functions used by the library example.

#include "deploy_model.h"
#pragma struct_model(classic) // This is important or kickc messes up the parameters ...
#pragma lib_configure

// Declare the procedures with the indicated calling convention.
#pragma lib_export(conio_c64_init)
#pragma lib_export(clrscr)
#pragma lib_export(gotoxy)
#pragma lib_export(wherex, wherey)
#pragma lib_export(screensize, cputln)
#pragma lib_export(cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma lib_export(kbhit, cursor, scroll )

#pragma lib_export(conio_cursor_x, conio_cursor_y, conio_line_text, conio_line_color)
#pragma lib_export(conio_textcolor, conio_display_cursor, conio_scroll_enable)

#pragma calling(__stackcall)

#pragma lib_export(__stackcall, cputc)

#pragma calling(__phicall)

#include <conio.h>


