Generate a calculation library that based on test2, adds the following:

- plus_and_multiply uses type unsigned int.

- min_and_multiply uses type unsigned long.

- The function plus_and_multiply adds two numbers and multiplies the result by 2.

- The function min_and_multiply subtracts two numbers and divides the result by 2.
  
- These functions are exported. The compiler automatically compiles exported functions using the configured
  calling convention, which can be __varcall or __stackcall.

- The library calc_lib contains an internal multiplication function
  which is used by the plus and min functions internally.
  Becaus the multiply function is internally to the library, 
  it will be optimized following the configured calling convention.
  
- We configure internally the __phicall calling convention.
  
- When the calc_lib is compiled with uplift, the parameters to this function will be
  uplifted to A, X or Y registers, including local variables etc.

- Validate the resulting calc_lib.asm and calc_lib.p files.

- Check the resulting calc_lib.o object file.

- Check the resulting calc_lib.a intermediary assembler file.

- Check the resulting main.asm final assembler.

Compile with:

`java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="makefile"`