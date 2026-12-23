## Overview

This set of sources is designed to demonstrate the functionality of a simple calculation library within the KickC
environment. The project consists of a library file that implements basic arithmetic functions and a demonstration file
that utilizes these functions. The purpose is to demonstrate how the KickC compiler can handle library functions,
including internal function calls within the library, and export them for use in other programs.

### File Descriptions

#### calc-lib.c

This file contains the implementation of a simple calculation library with basic arithmetic functions. It demonstrates
how to define and export library functions using KickC directives, including internal function calls within the library.

- **plus:** Adds two char values and then multiplies the result by 2 using an internal `multiply` function.
    ```c
    char plus(char a, char b) {
       char r = a + b;
       return multiply(r);
    }
    ```

- **min:** Subtracts the second char value from the first and then multiplies the result by 2 using an
  internal `multiply` function.
    ```c
    char min(char a, char b) {
       return multiply(a - b);
    }
    ```

- **multiply:** An internal function that multiplies a char value by 2.
    ```c
    char multiply(char d) {
       return d * 2;
    }
    ```

The `plus` and `min` functions are exported using the `#pragma lib_export` directive to make them available for use in
other programs. These exported functions will only use memory (zero-page memory or main memory). The `multiply` function
is an internal function and will be fully optimized by KickC, using potentially uplifted registers for enhanced
performance.

#### test2-internal-function.c

This file contains a demonstration program that uses the functions exported from the calculation library. It performs
arithmetic operations using the library functions and displays the results.

- **Using the Library Functions:** Calls the `plus` function with different arguments, adjusting the results and
  displaying them on the screen. It also calls the `min` function and displays the results.
    ```c
    r = plus(2, 4);
    *screen++ = r - 1;

    r = plus(9, 7);
    *screen++ = r;

    r = min(31, 8);
    *screen++ = r;

    r = min(38, 15);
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
