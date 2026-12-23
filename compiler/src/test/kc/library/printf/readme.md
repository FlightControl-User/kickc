# Printf Library Demonstration Compilation Briefing

## Overview

This source file is designed to demonstrate the usage of the `printf` library within the KickC environment. The program
showcases various formatting options provided by the `printf` function, including different data types and formatting
specifiers.

### File Descriptions

#### printf_test.c

This file contains a demonstration program that uses the `printf` library to print formatted output to the screen. The
key features demonstrated include:

- **Character Printing:** Shows how to print individual characters using the `%c` format specifier.
- **Unsigned Integer Printing:** Demonstrates printing unsigned integers using the `%u` format specifier, including the
  range from 0 to the maximum value of an unsigned 16-bit integer.
- **Signed Integer Printing:** Demonstrates printing signed integers using the `%i` format specifier, including the
  range from the minimum to the maximum value of a signed 16-bit integer.
- **Unsigned Long Integer Printing:** Demonstrates printing unsigned long integers using the `%lu` format specifier.
- **Signed Long Integer Printing:** Demonstrates printing signed long integers using the `%li` format specifier.
- **Unsigned Character Printing:** Demonstrates printing unsigned characters using the `%hhu` format specifier.
- **Signed Character Printing:** Demonstrates printing signed characters using the `%hhi` format specifier.
- **Pointer Address Printing:** Demonstrates printing pointer addresses using the `%p` format specifier.
- **Hexadecimal Printing:** Shows how to print values in hexadecimal format using the `%x` format specifier.

### Compilation Instructions

To compile this source file using the KickC compiler, follow these steps:

1. Ensure all source files and necessary library files are in the same directory.
2. Use the appropriate `makefile` to compile the source code.
3. Run the compiled program to see the `printf` library demonstration in action.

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

---
