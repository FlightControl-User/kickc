Here is the revised README file, including relevant fragments of the sources to explain their functionality:

---

# Eight Queens Problem Compilation Briefing

## Overview

This set of sources is designed to demonstrate the KickC library functionality.

The project implements the classic N Queens Problem using backtracking, demonstrating how to place eight queens on an 8x8 chess board such that no two queens share the same row, column, or diagonal. The implementation uses a core library of conio functions to manage the board display and user interaction. The purpose is to demonstrate how the KickC compiler can handle different memory models and calling conventions, and to show the resulting assembler and linker operations.

### File Descriptions

The implementation includes the core logic for solving the N Queens Problem and a conio library for screen manipulation and user interaction.

#### Eight Queens Logic:

- **Main Function:**
  The main function initializes the board, runs the queens algorithm, and displays the results.
    ```c
    void main() {
      clrscr();
      printf(" - n queens problem using backtracking -");
      printf("\nnumber of queens:%u", QUEENS);
      queens();
      printf("\n\nsolutions: %u\n", count);
      while(!kbhit());
    }
    ```

- **Queens Function:**
  The `queens` function generates all valid placements of queens on the board iteratively, similar to a depth-first search.
    ```c
    void queens() {
      char row = 1;
      while (1) {
        board[row]++;
        if (board[row] == QUEENS + 1) {
          board[row] = 0;
          if (row == 1) break;
          else row--;
        } else {
          if (legal(row, board[row])) {
            if (row == QUEENS) {
              ++count;
              #ifdef PRINT_SOLUTIONS
              print();
              #endif
            } else {
              row++;
            }
          }
        }
      }
    }
    ```

- **Legal Function:**
  The `legal` function checks if placing a queen at a given position is valid by ensuring no two queens threaten each other.
    ```c
    char legal(char row, char column) {
      for (char i = 1; i <= row - 1; ++i) {
        if (board[i] == column) return 0;
        else if (diff(board[i], column) == diff(i, row)) return 0;
      }
      return 1;
    }
    ```

- **Print Function:**
  The `print` function displays the current state of the board with queens placed.
    ```c
    void print() {
      gotoxy(0, 5);
      printf("\n#%u:\n ", count);
      for (char i = 1; i <= QUEENS; ++i) printf("%x", i);
      for (char i = 1; i <= QUEENS; ++i) {
        printf("\n%x", i);
        for (char j = 1; j <= QUEENS; ++j) {
          if (board[i] == j) printf("Q");
          else printf("-");
        }
      }
    }
    ```

#### Conio Library:

- **Screen Manipulation Functions:**
  The conio library provides functions for clearing the screen, moving the cursor, and checking for key presses.
    ```c
    void clrscr() {
        // Clear the screen
    }

    void gotoxy(int x, int y) {
        // Move cursor to position (x, y)
    }

    char kbhit() {
        // Check if a key is pressed
    }
    ```

### Specific Deployment Models

Consult the directories `mem_stackcall`, `mem_varcall`, `zp_stackcall`, and `zp_varcall`. Each directory's purpose is to demonstrate how KickC can handle the different memory models and calling conventions, and to show the resulting assembler optimizations:

1. **Main Memory using Var Call**
2. **Main Memory using Stack Call**
3. **Zero-Page Memory using Var Call**
4. **Zero-Page Memory using Stack Call**

Each directory contains a makefile ending with the extension `.m` and a `deploy_model.h` file. The makefile includes compilation instructions and lists the path/files being compiled. The `deploy_model.h` file specifies the memory model and calling convention using KickC compiler directives. For details on the compiler directives being used, consult the KickC manual.

---