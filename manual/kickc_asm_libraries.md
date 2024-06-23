# Creating and Using .asm Libraries in KickC

## 1. Introduction

.asm libraries are a new, powerful feature in KickC that allow for the creation of pre-compiled assembler libraries with flexible export facilities. These libraries can be easily imported into other programs, significantly speeding up compilation times and enabling efficient reuse of pre-compiled code across multiple projects. The `#pragma asm_library` directive plays a key role in defining and generating these libraries.

## 2. Benefits of Using .asm Libraries

Using .asm libraries provides several significant advantages:

1. **Faster Compilation Times**: By reusing pre-compiled code, you can significantly reduce the time needed to compile large programs.
2. **Code Reuse**: .asm libraries allow you to reuse code across multiple projects, promoting modularity and reducing redundancy.
3. **Reduced Zero-Page Footprint**: By carefully managing zero-page usage, you can optimize memory usage and avoid conflicts in your programs.
4. **Self-Contained Functions**: Ensuring that library functions are self-contained minimizes dependencies and potential issues with code duplication.
5. **Flexibility in Function Exporting**: The ability to selectively export functions helps maintain a clean and efficient library interface.

## 3. Purpose

The `#pragma asm_library` directive specifies that the output of the compilation should be an object file (.o) and an assembly source file (.asm). The object file can be linked by a linker, while the assembly source file provides a readable representation of the compiled code. This directive is particularly useful for creating libraries that can be imported and used in other assembly or C programs, enhancing modularity and code reuse.

## 4. Syntax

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

