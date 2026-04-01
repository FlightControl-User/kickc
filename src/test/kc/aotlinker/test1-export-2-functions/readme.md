# Calculation Library and Demo Compilation Briefing

## Overview

This set of sources is designed to demonstrate the functionality of a simple calculation library within the KickC
environment. The project consists of a library file that implements basic arithmetic functions and a demonstration file
that utilizes these functions. The purpose is to demonstrate how the KickC compiler can handle library functions and
export them for use in other programs.

### File Descriptions

#### calc-lib.c

This file contains the implementation of a simple calculation library with basic arithmetic functions. It demonstrates
how to define and export library functions using KickC directives.

- **plus:** A function that takes two unsigned char values and returns their sum.
- **min:** A function that takes two unsigned char values and returns the result of subtracting the second value from
  the first.

The library functions are exported using the `#pragma lib_export` directive to make them available for use in other
programs.

#### test1-export-2-functions.c

This file contains a demonstration program that uses the functions exported from the calculation library. It initializes
a screen memory area, performs arithmetic operations using the library functions, and displays the results.

- **Screen Initialization:** Initializes a 40x25 screen area by setting each position to a space character.
- **Using the Library Functions:** Calls the `plus` function with the arguments 5 and 6, and the `min` function with the
  arguments 53 and 20, then displays the results on the screen.

The program demonstrates how to include and use the functions from the `calc-lib.c` library.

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

