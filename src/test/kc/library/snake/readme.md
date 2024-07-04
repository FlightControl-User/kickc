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

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(cbm_plot)

#pragma calling(__phicall)
```

- Don't list the main() function. It is a library, there is no main().

- The #pragma lib_export(cbm_plot, cbm_line) exports the functions defined.
  Ensure all functions are listed between the brackets you create.

- KickC cannot convert a char to an int. A char is unsigned and an int is signed.
  Ensure that you use unsigned int where possible. Otherwise you must do explicit type casting.

- This is an 8 bit computer, avoid using loops with unsigned int.
  Try to use unsigned char where possible and nest one or more loops to achieve the desired result.

- KickC supports pointers of type char*.

- KickC support *screen++ = value.

----

Using the cbm_plot function of the plot library, create a snake that walks over the screen at at random intervals changes direction.
The snake gets longer and longer (every 4 steps). When the snake hits its own
tail, the logic stops.
A point is hex 0x51 and use a space 0x20 is to clean the point.


Concerning the plot library, ensure to add the following:

- cbm_width() - Returns the screen width.
- cbm_height() - Returns the screen height.


Remarks:

- There are no include files.
- Simulate rand() using bit shifts on an 8 bit computer.
- Multiple dimension arrays are not supported, only single dimension arrays.
- Define SCREEN_HEIGHT and SCREEN_WIDTH
- error: Runtime modulo not supported. % $28. Only module % 2, %4, % 8, % 16, % 32, % 64, % 128 etc are supported.
- Use a loop for Delay(). Remember, this is an 8 bit computer running at 1Mhz.
- The snake cannot turn 180 degrees (back) from the direction where it came from.
- The plot library is defined in an other source code. Don't list those functions in the snake logic.
- The snake must "move" over the screen. Every cycle, the top moves one further and the back of the snake also.
- main.c:83:9: error: Type inference case not handled number & bool
