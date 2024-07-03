### The printf library:

The library `print_lib` is a comprehensive KickC C library that contains `printf`
functions pre-compiles and packaged as a library, built on top of `concio`.
Using this library save a lot of compile time, as the printf functions and conio functions
are readily available in assembler and are linked into your program.

### The following functions are contained:

#### conio functions:

- **`void clrscr()`** - Clears the screen.
- **`void gotoxy(char x, char y)`** - Puts the cursor position at the x- and y-axis coordinates.
- **`char wherex()`** - Returns the current x-axis coordinate of the cursor.
- **`char wherey()`** - Returns the current y-axis coordinate of the cursor.
- **`void screensize(char *x, char *y)`** - Returns the screen size using the x- and y-axis char pointers.
- **`void cputln()`** - Puts a newline.
- **`void cputcxy(char x, char y, char c)`** - Prints a character c at the x- and y-axis coordinate.
- **`void cputs(const char *s)`** - Prints a character string.
- **`void cputsxy(char x, char y, const char *s)`** - Prints a character string at the x- and y-axis coordinate.
- **`char textcolor(char color)`** - Sets the text color.
- **`char bgcolor(char color)`** - Sets the background color.
- **`char bordercolor(char color)`** - Sets the border color.;
- **`char kbhit()`** - Returns the character of the keyboard key pressed. Does not wait for a key pressed.
- **`char cursor(char onoff)`** - Switches the cursor image.
- **`char scroll(char onoff)`** - Switches scrolling of the screen of an out-of-bounds cursor.
- **`void cputc(char c)`** - Prints a character at the cursor position.

#### printf functions:

- void printf_str(__zp void (*putc)(char), __zp const char *s);
extern __varcall __asm_import("printf_lib") void printf_uint(__zp void (*putc)(char), __zp unsigned int uvalue, __zp char format_min_length, __zp char format_justify_left, __zp char format_sign_always, __zp char format_zero_padding, __zp char format_upper_case, __zp char format_radix);
extern __varcall __asm_import("printf_lib") void printf_sint(__zp void (*putc)(char), __zp int value, __zp char format_min_length, __zp char format_justify_left, __zp char format_sign_always, __zp char format_zero_padding, __zp char format_upper_case, __zp char format_radix);
extern __varcall __asm_import("printf_lib") void printf_ulong(__zp void (*putc)(char), __zp unsigned long uvalue, __zp char format_min_length, __zp char format_justify_left, __zp char format_sign_always, __zp char format_zero_padding, __zp char format_upper_case, __zp char format_radix);
extern __varcall __asm_import("printf_lib") void printf_slong(__zp void (*putc)(char), __zp long value, __zp char format_min_length, __zp char format_justify_left, __zp char format_sign_always, __zp char format_zero_padding, __zp char format_upper_case, __zp char format_radix);
extern __varcall __asm_import("printf_lib") void printf_uchar(__zp void (*putc)(char), __zp char uvalue, __zp char format_min_length, __zp char format_justify_left, __zp char format_sign_always, __zp char format_zero_padding, __zp char format_upper_case, __zp char format_radix);
extern __varcall __asm_import("printf_lib") void printf_schar(__zp void (*putc)(char), __zp signed char value, __zp char format_min_length, __zp char format_justify_left, __zp char format_sign_always, __zp char format_zero_padding, __zp char format_upper_case, __zp char format_radix);
extern __phicall __asm_import("printf_lib") void conio_c64_init();
extern __phicall __asm_import("printf_lib") void __printf_lib_start();


Enjoy!
