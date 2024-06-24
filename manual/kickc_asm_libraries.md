# Build and use assembler libraries in KickC

## 1. Introduction

KickC now supports building multiple pre-compiled object files, containing the compiled assembler and meta data,
that can be used to link those object files into a functional program, similar to the functionality of the GCC compiler.  
This feature significantly speeds up your development process by enabling the creation and use of 
structured code libraries, promoting code reuse.

KickC's library facilities provide a clean way to define interfaces for your libraries 
using new `#pragma` and pre-compilation directives. These directives are used within your source code 
to specify which variables and functions are exported and imported, allowing the KickC compiler 
to appropriately manage these elements through the linker and .o files.

### Benefits of Using Code Libraries

- **Faster Compilation**: Reusing pre-compiled code significantly reduces the time needed to compile large programs.
- **Code Reuse**: .asm libraries enable code reuse across multiple projects, promoting modularity and reducing redundancy.
- **Reduced Zero-Page Footprint**: Careful management of zero-page usage optimizes memory usage and avoids conflicts in your programs.
- **Clean Interface**: Build clean library interfaces by only exporting the necessary functions and encapsulating the rest of the code within the library.
- **Linker Usage**: Utilize the linker to link multiple object (.o) files without re-compilation, streamlining the development process.

## 2. Summary of assembler library features

KickC provides several powerful features for building and using libraries:

1. **Multiple Object Files**: Allows creation and linking of multiple pre-compiled object files.
2. **Pre-compiler directives**: Use `#pragma` directives to define which variables and 
    functions are exported and imported, ensuring clean and maintainable interfaces.
3**Zero-Page Optimization**: Efficient management of zero-page usage to optimize memory and prevent conflicts.
4**Generated Headers**: Automatically generates header files containing the exported 
    function prototypes and global variables, so use in your .c source code as `#incude` files.

### Syntactic Features

Use the following keywords and directives, to create or use assembler libraries:

1. **`#pragma asm_library [("library_name")]`**:
    - **Purpose**: Indicates that the output of the compilation should result in an object file (.o)
       and a library assembly source file (.asm).
    - **Example**:
      ```c
      #pragma asm_library("my_asm_lib")
      ```
    - **Notes:**:
      - The name of the assembly library ´"library_name"´ can optionally be specified as a string between brackets,
        and must be one word (with optional underscores).
      - The usage of ´#pragma asm_library´ does not result a final program .prg.
         However, the resulting assembler library .asm file is compiled by KickAsm to ensure that 
         the assembler is syntactically correct.

2. **`#pragma calling(calling_convention)`**:
    - **Purpose**: Defines the calling convention for functions that follow this directive.
    - **Example**:
      ```c
      #pragma calling(__varcall)
      ```

3. **`#pragma asm_export(function_name)`**:
    - **Purpose**: Specifies which functions should be exported and included in the assembly library.
    - **Example**:
      ```c
      #pragma asm_export(function1)
      ```

4. **`#pragma asm_import("library_name", calling_convention, function1, function2, ...)`**:
    - **Purpose**: Imports functions from an external .asm library.
    - **Example**:
      ```c
      #pragma asm_import("conio_var", __varcall, clrscr, gotoxy, wherex, wherey)
      ```

5. **`.namespace` Directive**:
    - **Purpose**: Encapsulates assembler code within a specific scope to avoid naming conflicts and maintain organization.
    - **Example**:
      ```asm
      .namespace MyLib {
        // Assembler code here
      }
      ```

6. **Generated _asm.h File**:
    - **Purpose**: Contains function prototypes and global variables, making it easy to import and use libraries in other programs.
    - **Example**:
      ```c
      // mylib_asm.h
      extern __asm_import("mylib") void myFunction();
      ```

These new syntactic features in KickC streamline the process of creating, managing, and utilizing code libraries, enhancing both the efficiency and modularity of your programming projects.
## Syntax

The syntax for the `#pragma asm_library` directive is straightforward. It can take one optional parameter, which specifies the name of the assembly library to be generated. If no parameter is provided, the compiler uses the base name of the current file.

```c
#pragma asm_library ["library_name"]
```

### 4.1 Parameters

- `library_name` (optional): The name of the assembly library to be generated. If this parameter is omitted, the compiler uses the base name of the source file.

## 5. Example Usage

Here's a basic example of how to use the `#pragma asm_library` directive:

```c
#pragma asm_library("my_asm_lib")

// Function declarations and exports
#pragma calling(__varcall)
#pragma asm_export(function1)
#pragma asm_export(function2)

#include <some_header.h>

// Function definitions
void function1() {
    // Implementation of function1
}

void function2() {
    // Implementation of function2
}
```

In this example:
- `#pragma asm_library("my_asm_lib")` directs the compiler to include the library within the assembly file as a namespace `my_asm_lib`.
- `#pragma calling(__varcall)` specifies the calling convention for the functions that follow.
- `#pragma asm_export(function1)` and `#pragma asm_export(function2)` export the specified functions to the assembly library.

## 6. Detailed Steps for Using `#pragma asm_library`

### 6.1 Include the `#pragma asm_library` Directive

Place the directive at the beginning of your C source file, optionally specifying the library name.

```c
#pragma asm_library("my_asm_lib")
```

### 6.2 Set the Calling Convention

Use `#pragma calling` to define the calling convention for the functions you intend to export.

```c
#pragma calling(__varcall)
```

### 6.3 Export Functions

Use `#pragma asm_export` to specify which functions should be included in the assembly library.

```c
#pragma asm_export(function1)
#pragma asm_export(function2)
```

### 6.4 Define and Implement Functions

Write the actual function definitions that will be part of the assembly library.

```c
void function1() {
    // Implementation
}

void function2() {
    // Implementation
}
```

### 6.5 Compile the Code

Compile your code with a compiler that supports the `#pragma asm_library` directive. The compiler will generate an object file (.o) and an assembly file (.asm) with the same name as the C source file. The specified library name will be used as a namespace within the .asm source file.

## 7. Importing Functions from .asm Libraries

To use functions from an .asm library in your code, you can use the `#pragma asm_import` directive. This directive tells the compiler that certain functions are imported from external object (.o) files, and it will refer to them without expecting any C source for them.

### 7.1 Syntax

The syntax for the `#pragma asm_import` directive is as follows:

```c
#pragma asm_import("library_name", calling_convention, function1, function2, ...)
```

### 7.2 Parameters

- `library_name`: The name of the library from which functions are being imported.
- `calling_convention`: The calling convention used for the imported functions (e.g., `__varcall`, `__stackcall`).
- `function1, function2, ...`: The names of the functions being imported.

### 7.3 Example Usage

Here's an example of how to use the `#pragma asm_import` directive:

```c
#pragma asm_import("conio_var", __varcall, clrscr, gotoxy, wherex, wherey)
#pragma asm_import("conio_var", __varcall, screensize, screensizex, screensizey, cputln)
#pragma asm_import("conio_var", __varcall, cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor)
#pragma asm_import("conio_var", __varcall, kbhit, cursor, scroll)
#pragma asm_import("conio_var", __varcall, screenlayer1, screenlayer2)
#pragma asm_import("conio_var", __varcall, cpeekc, cpeekcxy, kbhit)
#pragma asm_import("conio_var", __stackcall, cputc)
```

### Generated _asm.h File

When compiling a library, KickC generates an accompanying _asm.h file. This file contains all the function prototype signatures, parameter types, and memory/register usage. It also includes any important global variables. Additionally, the calling convention for each function is included as a directive. This header file facilitates the importing of these pre-compiled functions and variables into other C programs.

#### Example Generated _asm.h File

Here is an example of a generated _asm.h file:

```c
// conio_var_asm.h

extern __asm_import("conio_var") __zp char conio_cursor_x;
extern __asm_import("conio_var") __zp char conio_cursor_y;
extern __asm_import("conio_var") __zp char *conio_line_text;
extern __asm_import("conio_var") __zp char conio_display_cursor;
extern __asm_import("conio_var") __zp char conio_scroll_enable;

extern __varcall __asm_import("conio_var") void clrscr();
extern __varcall __asm_import("conio_var") void gotoxy(__zp char x, __zp char y);
extern __varcall __asm_import("conio_var") __zp char wherex();
extern __varcall __asm_import("conio_var") __zp char wherey();
extern __varcall __asm_import("conio_var") void screensize(__zp char *x, __zp char *y);
extern __varcall __asm_import("conio_var") void cputln();
extern __varcall __asm_import("conio_var") void cputcxy(__zp char x, __zp char y, __zp char c);
extern __varcall __asm_import("conio_var") void cputs(__zp const char *s);
extern __varcall __asm_import("conio_var") void cputsxy(__zp char x, __zp char y, __zp const char *s);
extern __varcall __asm_import("conio_var") __zp char kbhit();
extern __varcall __asm_import("conio_var") __zp char cursor(__zp char onoff);
extern __varcall __asm_import("conio_var") __zp char scroll(__zp char onoff);
extern __stackcall __asm_import("conio_var") void cputc(__register(A) char c);
extern __phicall __asm_import("conio_var") void __conio_var_start();
```

### Using the Generated _asm.h File

To use the functions and variables from the generated _asm.h file in your main C program, include the header file and make the necessary function calls.

#### Example Usage in a C Program

```c
#include "conio_var_asm.h"

int main() {
    // Clear the screen
    clrscr();
    
    // Move the cursor to position (10, 5)
    gotoxy(10, 5);
    
    // Print a character at the current cursor position
    cputc('A');
    
    // Check if a key is hit
    if (kbhit()) {
        // Print a message
        cputs("Key pressed!");
    }

    return 0;
}
```

In this example:
- The `#include "conio_var_asm.h"` directive includes the generated header file.
- Functions such as `clrscr()`, `gotoxy()`, and `cputc()` are called as if they were regular C functions, but they are actually imported from the `conio_var` assembly library.

