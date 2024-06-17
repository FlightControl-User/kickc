#pragma asm_import("print_lib", __varcall, clrscr, gotoxy, wherex, wherey)
#pragma asm_import("print_lib", __varcall, screensize, screensizex, screensizey, cputln )
#pragma asm_import("print_lib", __varcall, cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor )
#pragma asm_import("print_lib", __varcall, kbhit, cursor, scroll )
#pragma asm_import("print_lib", __varcall, screenlayer1, screenlayer2)
#pragma asm_import("print_lib", __varcall, cpeekc, cpeekcxy)

#pragma asm_import("print_lib", __varcall, printf_str)
#pragma asm_import("print_lib", __varcall, printf_uint, printf_sint)
#pragma asm_import("print_lib", __varcall, printf_ulong, printf_slong)
#pragma asm_import("print_lib", __varcall, printf_uchar, printf_schar)

#pragma asm_import("print_lib", __stackcall, cputc)

#include <printf.h>
