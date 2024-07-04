Sure, here is the updated README file:

---

# Alphabet Compilation Briefing

## Overview

This set of sources is designed to demonstrate the KickC library functionality.

The project consists of several C source files that showcase a sequence of character manipulations using functions that increment a given character by a certain value. Each source file builds upon the previous ones, culminating in a library that uses all the defined functions. The purpose is to demonstrate how the KickC compiler can handle different memory models and calling conventions, and to show the resulting assembler and linker operations.

### Files

1. **alphabet-a.c**
2. **alphabet-b.c**
3. **alphabet-c.c**
4. **alphabet-d.c**
5. **alphabet-e.c**
6. **alphabet-library.c**

### File Descriptions

1. **alphabet-a.c**
   - Defines the function `letter_a` which increments a character by 1.
    ```c
    char letter_a(char c) {
        return c + 1;
    }
    ```

2. **alphabet-b.c**
   - Includes the prototype of `letter_a` and defines the function `letter_b` which increments the result of `letter_a` by 1.
    ```c
    char letter_b(char c) {
        return letter_a(c) + 1;
    }
    ```

3. **alphabet-c.c**
   - Includes the prototypes of `letter_a` and `letter_b` and defines the function `letter_c` which increments the result of `letter_b` by 1.
    ```c
    char letter_c(char c) {
        return letter_b(c) + 1;
    }
    ```

4. **alphabet-d.c**
   - Defines the functions `letter_a`, `letter_b`, `letter_c`, and `letter_d` which increment a character by successive values, utilizing previously defined functions.
    ```c
    char letter_a(char c) {
        return c + 1;
    }

    char letter_b(char c) {
        return letter_a(c) + 1;
    }

    char letter_c(char c) {
        return letter_b(c) + 1;
    }

    char letter_d(char c) {
        return letter_c(c) + 1;
    }
    ```

5. **alphabet-e.c**
   - Includes the prototype of `letter_d` and defines the function `letter_e` which increments the result of `letter_d` by 1.
    ```c
    char letter_e(char c) {
        return letter_d(c) + 1;
    }
    ```

6. **alphabet-library.c**
   - Includes all the prototypes and demonstrates the usage of these functions by printing the results of character manipulations to the screen.
    ```c
    void main() {
        char letter = 0;
        *screen++ = letter_e(letter);
        *screen++ = letter_d(letter);
        *screen++ = letter_c(letter);
        *screen++ = letter_b(letter);
        *screen++ = letter_a(letter);
        *screen++ = letter_a(letter) + letter_b(letter);
    }
    ```

### Specific Deployment Models

Consult the directories `mem_stackcall`, `mem_varcall`, `zp_stackcall`, and `zp_varcall`. Each directory's purpose is to demonstrate how KickC can handle the different memory models and calling conventions, and to show the resulting assembler optimizations:

1. **Main Memory using Var Call**
2. **Main Memory using Stack Call**
3. **Zero-Page Memory using Var Call**
4. **Zero-Page Memory using Stack Call**

Each directory contains a makefile ending with the extension `.m` and a `deploy_model.h` file. The makefile includes compilation instructions and lists the path/files being compiled. The `deploy-model.h` file specifies the memory model and calling convention using KickC compiler directives. For details on the compiler directives being used, consult the KickC manual.

---