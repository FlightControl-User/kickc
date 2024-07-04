#pragma lib_import("print_lib", __varcall, clrscr, gotoxy, wherex, wherey)
#pragma lib_import("print_lib", __varcall, screensize, screensizex, screensizey, cputln )
#pragma lib_import("print_lib", __varcall, cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma lib_import("print_lib", __varcall, kbhit, cursor, scroll )
#pragma lib_import("print_lib", __varcall, screenlayer1, screenlayer2)
#pragma lib_import("print_lib", __varcall, cpeekc, cpeekcxy)

#pragma lib_import("print_lib", __varcall, printf_str)
#pragma lib_import("print_lib", __varcall, printf_uint, printf_sint)
#pragma lib_import("print_lib", __varcall, printf_ulong, printf_slong)
#pragma lib_import("print_lib", __varcall, printf_uchar, printf_schar)

#pragma lib_import("print_lib", __stackcall, cputc)

#include <printf.h>
