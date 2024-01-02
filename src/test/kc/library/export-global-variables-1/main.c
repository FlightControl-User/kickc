#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include <set_asm.h>

//#include "set.c"

extern char __asm_import("set") set_total = 10;

#include <conio.h>
#include <stdio.h>
#include <printf.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    clrscr();
    for(char i=0; i<set_total; i++) {
        char data  = set_array[i];
        printf("set[%u] = %u\n", i, data);
    }
}