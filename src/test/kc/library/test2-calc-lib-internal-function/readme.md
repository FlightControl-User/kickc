### Example:

Prints `OK ...` at the top of the screen on a Commodore 64.
Uses calc_lib library to calculate the letters and symbols.

### Generates a calculation library:

- The function `plus_and_multiply` adds two numbers and multiplies the result by 2.
- The function `min_and_multiply` subtracts two numbers and multiplies the result by 2.
- These functions are exported. The compiler automatically compiles exported functions using the configured
  calling convention, which can be __varcall or __stackcall.
- The library calc_lib contains an internal multiplication function which is used by the plus and min functions internally.
  Because the multiply function is internally to the library, it will be optimized using the configured calling convention.
- When the calc_lib is compiled with uplift, the parameters to this function will be uplifted to A, X or Y registers, including local variables etc.

### Things to do:

Compile the library calc_lib.c and use it with the main.c using the makefile:  
`java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="makefile"`

- Validate the resulting calc_lib.asm and calc_lib.p files.
- Check the resulting calc_lib.o object file.
- Check the resulting calc_lib.a intermediary assembler file.
- Check the resulting main.asm final assembler.
