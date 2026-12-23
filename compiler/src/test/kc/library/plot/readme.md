### The plot library

The library `plot_lib` is a small KickC C library that contains functions to draw characters on the screen
of the Commodore 64, our famous 8-bit computer. The screen uses the default at 0x0400 and is 40x25 characters.
It contains small functions that can plot a characters using the screen address.

The various folders build the library incrementally, adding features.
It demonstrates how a library can be built incrementally, embedding various useful functions per subject.

### The following functions are contained:

**cbm_clear()**
Clears the screen.

**cbm_plot(unsigned char c, unsigned char x, unsigned char y)**
plots a character c at the specific x and y.

**cbm_line(unsigned char c, unsigned char x1, unsigned char y1, unsigned char x2, unsigned char y2)**
Draws a line from the x1,y1 coordinate to the x2,y2 coordinate using the given character c.

Enjoy!
