#pragma encoding(screencode_mixed)
#pragma struct_model(classic) // This is important or kickc messes up the parameters ...
#pragma zp_reserve($0..$1f)

#include "printf_lib_asm.h"

#include <conio.h>
#include <printf.h>

void main() {

    volatile char char_test = 'F';

    clrscr();

    printf("embedded printf statements demonstration\n\n");

    printf("char = %c\n", 'a');
    printf("unsigned int = %u to %u\n", (unsigned int)0, (unsigned int)((1<<16)-1));
    printf("signed int = %i to %i\n", (signed int)(-((1<<15))), (signed int)((1<<15)-1));
    printf("unsigned long = %lu to %lu\n", (unsigned long)0, (unsigned long)1<<32-1);
    printf("signed long = %li to %li\n", (signed long)-((1<<31)), (signed long)((1<<31)-1));
    printf("unsigned char = %hhu to %hhu\n", (unsigned char)0, (unsigned char)((1<<8)-1));
    printf("signed char = %hhi to %hhi\n", (signed char)-((1<<7)), (signed char)((1<<7)-1));
    printf("pointer address = %p to %p\n", (char*)0, (char*)0xFFFF);
    printf("hexadecimal char = %03x\n", char_test);
}