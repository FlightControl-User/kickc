# Single library with export all functions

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

### Compilation Instructions

To compile these source files using the KickC compiler, follow these steps:

1. Ensure all source files and necessary library files are in the same directory.
2. Compile the library calc-lib.c as a single program.
3. It should result in an .o file being generated, without a .prg or other executable object being created.
