# Build and use assembler libraries in KickC

## 1. Introduction

KickC now supports building multiple pre-compiled object files, containing the compiled assembler and meta data,
that can be used to link those object files into a functional program, similar to the functionality of the GCC
compiler.  
This feature significantly speeds up your development process by enabling the creation and use of
structured code libraries, promoting code reuse.

KickC's library facilities provide a clean way to define interfaces for your libraries
using new `#pragma` and function/variable directives. These directives are used within your source code
to specify which functions/variables are exported and imported, allowing the KickC compiler to link 
your program together from these libary object (.o) files.

The reason why it is needed to use these directives versus a standard C compiler, is to tell KickC 
during compilation that these exported functions/variable __input parameters__ and potential __return value__
are not to be optimized. The functions and variables are considered the "interface" of the library
to be called by other programs and later to be linked by the linker. 
However, not all functions should be exported when creating a library!  

By carefully exporting the key functions of the library, thus defining the library interface, 
all the other used (internal) library functions will be fully optimized and will result in 
result in compiles with acceptable fast assembler code after linkage! For example, you don't want to 
export the function ´memcpy(char* dst, char* src)´ in your library, as you want this function 
to be fully optimized when used within your library assembler code!

### Benefits of Using Code Libraries

- **Faster Compilation**: Reusing pre-compiled code significantly reduces the time needed to compile large programs.
- **Code Reuse**: .asm libraries enable code reuse across multiple projects, promoting modularity and reducing
  redundancy.
- **Reduced Zero-Page Footprint**: Careful management of zero-page usage optimizes memory usage and avoids conflicts in
  your programs.
- **Clean Interface**: Build clean library interfaces by only exporting the necessary functions and encapsulating the
  rest of the code within the library.
- **Linker Usage**: Utilize the linker to link multiple object (.o) files without re-compilation, streamlining the
  development process.

## 2. Examples

The test folder structure of KickC provides some good examples how libraries are defined and used.
Learn by example and doing, it is the fastest way to learn how libraries work and its use cases.

The folder structure can be found here: `kickc/src/test/kc/library`.
Use the examples, examine the source code and try it out. 
I've tried to keep the target platforms generic, like the Commodore 64 or the PET8032.

Over time, I have a strategy to create more .o files from the standard KickC library repository.

## 2. Pre-compiler assembler library features

KickC provides several powerful pre-compiler level features for building and using libraries:

1. **Create assembler libraries using `#pragma asm_library [("library_name")]`**:
    - **Purpose**: Use `#pragma asm_library` to create an assembler library from a .c source file.
      Indicates that the output of the compilation should result in an object file (.o)
      and a library assembly source file (.asm).
    - **Variations**:
        - `#pragma asm_library`: The resulting assembler library has the same name as the (first) .c source base file
          name.
        - `#pragma asm_library [("library_name")]`: The resulting assembler library has the name  `library_name`.
   - **Examples**:
     ```c
     // Create an assembler library my_asm_lib
     #pragma asm_library("my_asm_lib")
      
     // Create an assembler library with the same name as the source file
     #pragma asm_library
     ```
   - **Notes:**:
       - The name of the assembly library `"library_name"` can optionally be specified as a string between brackets,
         and must be one word (with optional underscores).
       - Compilation of .c source files containing `#pragma asm_library` result in an object file being created
         that contains the assembler that will be used by the linker. Additionally, an .asm source file is created that
         contains the assembler of the library, for manual inspection in readable format.
         This .asm file is not used by the linker.
       - Compilation of .c source files containing `#pragma asm_library` do not result a final program .prg.
         However, the resulting assembler library .asm file is compiled by KickAsm to ensure that
         the generated assembler is syntactically correct.
       - If `#pragma asm_library` is specified in a C source and no functions are exported either using 
         `#pragma asm_export` or `__asm_export`, then all functions within this assembler library are exported, 
         resulting in less efficient code. It is important to only export those functions of the library 
         that define the "interface" of the library.

2. **Export functions and variables using`#pragma asm_export` or `__asm_export`**:
    - **Purpose**: Specifies which functions should be exported to the assembly library as the "interface" functions
      of the assembler library. Local variables, parameters and return values are automatically exported.
    - **Variations**:
        - `#pragma asm_export(calling_convention, foo1, foo2, ...)`: Exports for the declared assembler library the
          functions. However, the first parameter is the `calling_convention` used by the functions, which can be
          `__stackcall` or `__varcall`.
        - `#pragma asm_export(var1, var2, ...)`: Exports for the declared library the global variables. Only
          global variables can be specified.
        - `__asm_export`: Used at function definition level to indicate the function or global variable is to be
          exported.
    - **Examples**:
      ```c
      #pragma asm_library
        
      // Export a function sum_list() which needs to be called using the __varcall calling convention.
      #pragma asm_export(__varcall, sum_list)
        
      // Exports functions add_to_list(), remove_from_list(), update_list() using the current calling convention.
      #pragma calling(__varcall)
      #pragma asm_export(add_to_list, remove_from_list, update_list)
        
      // Export the global variable list_count
      __asm_export char list_count = 0;
        
      // Export the global variable list_variance.
      #pragma asm_export(list_variance)
      char list_variance = 0;
        
      // Export the function create_list
      __asm_export char create_list(char c) { ... }
        
      unsigned int sum_list(unsigned int a, unsigned int b) { ... }
      void add_to_list(list* node) { ... }
      void remove_from_list(list* node) { ... }
      void update_list(list* node, char value) { ... }
      ```

   3. **Import Functions and Variables Using `#pragma asm_import` or `__asm_import`**:
       - **Purpose**: Specifies which functions and variables should be imported from an external assembly library,
         allowing them to be used in your .C code without requiring the source definition.
       - **Variations**:
           - `#pragma asm_import("library_name", calling_convention, foo1, foo2, ...)`: Imports functions from the
             specified assembly library. The first parameter is the `library_name` from which functions are
             imported,
             and the second is the `calling_convention` (such as `__stackcall` or `__varcall`) used by the
             functions.
           - `#pragma asm_import("library_name", var1, var2, ...)`: Imports global variables from the
             specified assembly library. Only global variables can be specified.
       - `__asm_import("library_name")`: Used at the function or variable declaration level to indicate that
         the function or global variable is to be imported from the specified library.
       - **Examples**:
      ```c
      // Import a function sum_list() from the "my_asm_lib" library,
      // which is called using the __varcall calling convention.
      #pragma asm_import("my_asm_lib", __varcall, sum_list)
     
      // Imports functions add_to_list(), remove_from_list(), update_list() 
      // from the "my_asm_lib" library, using the __varcall calling convention.
      #pragma asm_import("my_asm_lib", __varcall, add_to_list, remove_from_list, update_list)
     
      // Import the global variable list_count from the "my_asm_lib" library.
      #pragma asm_import("my_asm_lib", list_count)
     
      // Declare and import the global variable list_variance.
      __asm_import("my_asm_lib") char list_variance;
     
      // Declare and import the function create_list() from the "my_asm_lib" library.
      __asm_import("my_asm_lib") char create_list(char c);
      
      void main() {
          // Use the imported function sum_list
          unsigned int result = sum_list(3, 4);
         
          // Use the imported function create_list
          create_list('A');
         
          // Use the imported function add_to_list
          list my_node;
          add_to_list(&my_node);
         
          // Use the imported global variable list_count
          list_count++;
         
          // Use the imported global variable list_variance
          list_variance = 5;
      }
      ```

   4. **Use the generated _asm.h file to `#include` the assembler library interface definitions**:
       - **Purpose**: Lets the compiler create a header file containing the assembler library import definitions of
         functions and global variables, making it easy to import and use the library in other programs
         as an `#include` file.
       - **Example**:
          ```c
          // mylib_asm.h
          extern __asm_import("mylib") void myFunction();
        
          // program.c
          #include mylib_asm.h
    
          int main() { ... }
          ```

## 3. The compilation

You can compile a simple sample KickC program by doing the following:

**MacOS**
- Start a Terminal
- cd to the folder containing KickC
- Enter the command `bin/kickc.sh -e examples/helloworld/helloworld.c`

**Windows**
- Start a Command Prompt
- cd to the folder containing KickC
- Enter the command `bin\kickc.bat -e examples\helloworld\helloworld.c`

This compiles the helloworld KickC program `examples/helloworld/helloworld.c`   
and produces:

- an object file in `examples/helloworld/helloworld.o`
- assembler code of the generated object in `examples/helloworld/helloworld.asm`.
- the output program in `examples/helloworld/helloworld.prg`.

A library gets compiled in a similar fashion, but no .prg will be created:

**MacOS**
- Start a Terminal
- cd to the folder containing KickC
- Enter the command `bin/kickc.sh -e libraries/helloworld/helloworld_lib.c`

**Windows**
- Start a Command Prompt
- cd to the folder containing KickC
- Enter the command `bin\kickc.bat -e libraries\helloworld\helloworld_lib.c`

This compiles the helloworld KickC library `libraries/helloworld/helloworld_lib.c`   
and produces:

- an object file in `libraries/helloworld/helloworld.o`
- assembler code of the generated object in `libraries/helloworld/helloworld.asm`.

There is no output program, because a library does not contain a main function.
So, libraries are to be imported and used by main programs.

Therefore, find the command to compile the main program, together with the library:

**MacOS**
- Start a Terminal
- cd to the folder containing KickC
- Enter the command `bin/kickc.sh -e libraries/helloworld/helloworld_main.c libraries/helloworld/helloworld_lib.c`

**Windows**
- Start a Command Prompt
- cd to the folder containing KickC
- Enter the command `bin\kickc.bat -e libraries\helloworld\helloworld_main.c libraries\helloworld\helloworld_lib.c`

Note that KICKC will skip the compilation of the `helloworld_lib.c` and will use the `helloworld_lib.o` file instead.

The compilation will result in helloworld_main.prg being created, because `helloworld_main.c` is not a library and
contains a main() function.





