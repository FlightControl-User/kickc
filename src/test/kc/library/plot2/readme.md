Plot is a small KickC C library that contains functions to draw characters on the screen
of the Commodore 64, which is an 8-bit computer.
The screen starts at 0x0400 and is 40x25 characters.
It contains small functions that can plot a characters using the screen address.

The following functions are contained in the plot library:

- cbm_clear() - Fills the screen with spaces (0x20).

- cbm_plot(unsigned char c, unsigned char x, unsigned char y) - plots a character c at the specific x and y.

- cbm_line(unsigned char c, unsigned char x1, unsigned char y1, unsigned char x2, unsigned char y2) - draws a line from the x1,y1 coordinate to the x2,y2 coordinate using the given character c.





Note: There are some specifics with KickC C language.

- A calculation of type char always returns a char as a result. Not an int.
  When a calculation requires a result broader than a char, ensure that the result
  is stored in an int or an unsigned int.

- Don't include c64.h.

- Don't use conio.h or stdio.h.

- Don't use any header files!

- Always add the following at the top of the program:
```
#pragma encoding(screencode_mixed)

#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)
#pragma asm_export(cbm_plot)

#pragma calling(__phicall)
```

- Don't list the main() function. It is a library, there is no main().

- The #pragma asm_export(cbm_plot, cbm_line) exports the functions defined.
  Ensure all functions are listed between the brackets you create.

- KickC cannot convert a char to an int. A char is unsigned and an int is signed.
  Ensure that you use unsigned int where possible. Otherwise you must do explicit type casting.

- This is an 8 bit computer, avoid using loops with unsigned int. 
Try to use unsigned char where possible and nest one or more loops to achieve the desired result.

- KickC supports pointers of type char*.

- KickC support *screen++ = value.