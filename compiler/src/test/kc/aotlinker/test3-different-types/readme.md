## Overview

This set of sources is designed to demonstrate the functionality of a calculation library within the KickC environment.
The project consists of a library file that implements basic arithmetic functions with different data types and a
demonstration file that utilizes these functions. The purpose is to demonstrate how the KickC compiler can handle
library functions that manage different types, coalescing memory and uplifting it for optimized performance.

#### calc-lib.c

This file contains the implementation of a calculation library with basic arithmetic functions that handle different
data types. It demonstrates how to define and export library functions using KickC directives, including internal
function calls within the library.

- **plus:** Adds two `unsigned int` values and then multiplies the result by 2 using an internal `multiply` function.
    ```c
    unsigned int plus(unsigned int a, unsigned int b) {
       unsigned int r = a + b;
       return (unsigned int)multiply(r);
    }
    ```

- **min:** Subtracts the second `unsigned long` value from the first and then divides the result by 2 using an
  internal `divide` function.
    ```c
    unsigned long min(unsigned long a, unsigned long b) {
       return divide(a - b);
    }
    ```

- **multiply:** An internal function that multiplies an `unsigned long` value by 2.
    ```c
    unsigned long multiply(unsigned long m) {
       return m * 2;
    }
    ```

- **divide:** An internal function that divides an `unsigned long` value by 2.
    ```c
    unsigned long divide(unsigned long d) {
       return d / 2;
    }
    ```

The `plus` and `min` functions are exported using the `#pragma lib_export` directive to make them available for use in
other programs. These exported functions will use memory (zero-page memory or main memory), while the `multiply`
and `divide` functions are internal and will be fully optimized by KickC, using potentially uplifted registers for
enhanced performance.

#### test3-different-types.c

This file contains a demonstration program that uses the functions exported from the calculation library. It performs
arithmetic operations using the library functions and displays the results.

- **Using the Library Functions:** Calls the `plus` and `min` functions with different arguments and displays the
  results on the screen.
    ```c
    r = min(65814, 65792);
    *screen++ = r;

    r = plus((unsigned int)517, (unsigned int)523);
    *screen++ = r;

    r = min(160, 68);
    *screen++ = r;

    r = min(3436908, 3436816);
    *screen++ = r;

    r = plus(11, 12);
    *screen++ = r;
    ```

The program demonstrates how to include and use the functions from the `calc-lib.c` library, including internal function
calls within the library.

### Compilation Instructions

To compile these source files using the KickC compiler, follow these steps:

1. Ensure all source files and necessary library files are in the same directory.
2. Use the appropriate `makefile` to compile the source code.
3. Run the compiled program to see the demonstration of the calculation library in action.

### Specific Deployment Models

Consult the directories `mem_stackcall`, `mem_varcall`, `zp_stackcall`, and `zp_varcall` for specific deployment models.
Each directory's purpose is to demonstrate how KickC can handle different memory models and calling conventions, and to
show the resulting assembler optimizations:

1. **Main Memory using Var Call**
2. **Main Memory using Stack Call**
3. **Zero-Page Memory using Var Call**
4. **Zero-Page Memory using Stack Call**

Each directory contains a makefile ending with the extension `.m` and a `deploy_model.h` file. The makefile includes
compilation instructions and lists the path/files being compiled. The `deploy_model.h` file specifies the memory model
and calling convention using KickC compiler directives. For details on the compiler directives being used, consult the
KickC manual.

