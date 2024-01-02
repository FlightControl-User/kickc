#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#define ARRAY_SIZE 10
#define DUMMY_SIZE 1024

struct set_array_s {
    char x[ARRAY_SIZE];
    char dummy[DUMMY_SIZE];
    char y[ARRAY_SIZE];
};

#include <set_asm.h>

//#include "set.c"

#include <conio.h>
#include <stdio.h>
#include <printf.h>

__export char r; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    clrscr();
    for(char i=0; i<set_total; i++) {
        char data  = set_array.y[i];
        printf("set[%u] = %u\n", i, data);
    }
}