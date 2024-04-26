#include <conio.h>
#include <stdlib.h>
#include <string.h>
#include <printf.h>

// Buffer used for stringified number being printed
__asm_export struct printf_buffer_number printf_buffer;

// Print a formatted string.
// https://en.wikipedia.org/wiki/Printf_format_string
// This implementation supports decimal, octal and hexadecimal radix. It supports min length, left/right justify, zero-padding and always-sign.
__intrinsic void printf(char* format, ...);

/// Print a NUL-terminated string
void printf_str(void (*putc)(char), const char* s) {
    char c;
    while(c=*s++)
        putc(c);
}

// Print a padding char a number of times
void printf_padding(void (*putc)(char), char pad, char length) {
    for(char i=0;i<length; i++)
        putc(pad);
}

// Print a signed long using a specific format
void printf_slong(void (*putc)(char), signed long value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
    // Handle any sign
    printf_buffer.sign = 0;
    if(value<0) {
        // Negative
         value = -value;
         printf_buffer.sign = '-';
    } else {
        // Positive
        if(format_sign_always)
            printf_buffer.sign = '+';
    }
    // Format number into buffer
    unsigned long uvalue = (unsigned long)value;
    ultoa(uvalue, printf_buffer.digits, format_radix);
    // Print using format
    printf_number_buffer(putc, printf_buffer, format_min_length, format_justify_left, format_sign_always, format_zero_padding, format_upper_case, format_radix);
}

// Print an unsigned int using a specific format
void printf_ulong(void (*putc)(char), unsigned long uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
    // Handle any sign
    printf_buffer.sign = format_sign_always?'+':0;
    // Format number into buffer
    ultoa(uvalue, printf_buffer.digits, format_radix);
    // Print using format
    printf_number_buffer(putc, printf_buffer, format_min_length, format_justify_left, format_sign_always, format_zero_padding, format_upper_case, format_radix);
}


// // Print a signed integer using a specific format
void printf_sint(void (*putc)(char), signed int value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
    // Handle any sign
    printf_buffer.sign = 0;
    if(value<0) {
        // Negative
         value = -value;
         printf_buffer.sign = '-';
    } else {
        // Positive
        if(format_sign_always)
            printf_buffer.sign = '+';
    }
    // Format number into buffer
    unsigned int uvalue = (unsigned int)value;
    utoa(uvalue, printf_buffer.digits, format_radix);
    // Print using format
    printf_number_buffer(putc, printf_buffer, format_min_length, format_justify_left, format_sign_always, format_zero_padding, format_upper_case, format_radix);
}

// Print an unsigned int using a specific format
void printf_uint(void (*putc)(char), unsigned int uvalue, char format_min_length, char format_justify_left, 
                 char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
// void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
    // Handle any sign
    printf_buffer.sign = format_sign_always?'+':0;
    // Format number into buffer
    utoa(uvalue, printf_buffer.digits, format_radix);
    // Print using format
    printf_number_buffer(putc, printf_buffer, format_min_length, format_justify_left, format_sign_always, format_zero_padding, format_upper_case, format_radix);
}

// Print a signed char using a specific format
void printf_schar(void (*putc)(char), signed char value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
    // Handle any sign
    printf_buffer.sign = 0;
    if(value<0) {
        // Negative
         value = -value;
         printf_buffer.sign = '-';
    } else {
        // Positive
        if(format_sign_always)
            printf_buffer.sign = '+';
    }
    // Format number into buffer
    unsigned char uvalue = (unsigned char)value;
    uctoa(uvalue, printf_buffer.digits, format_radix);
    // Print using format
    printf_number_buffer(putc, printf_buffer, format_min_length, format_justify_left, format_sign_always, format_zero_padding, format_upper_case, format_radix);
}

// Print an unsigned char using a specific format
void printf_uchar(void (*putc)(char), unsigned char uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
    // Handle any sign
    printf_buffer.sign = format_sign_always?'+':0;
    // Format number into buffer
    uctoa(uvalue, printf_buffer.digits, format_radix);
    // Print using format
    printf_number_buffer(putc, printf_buffer, format_min_length, format_justify_left, format_sign_always, format_zero_padding, format_upper_case, format_radix);
}

// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
void printf_number_buffer(void (*putc)(char), struct printf_buffer_number buffer, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix) {
    signed char padding = 0;
    if(format_min_length) {
        // There is a minimum length - work out the padding
        signed char len = (signed char)strlen(buffer.digits);
        if(buffer.sign) len++;             
        padding = (signed char)format_min_length - len;
        if(padding<0) padding = 0;
    }
    if(!format_justify_left && !format_zero_padding && padding)
        printf_padding(putc, ' ',(char)padding);
    if(buffer.sign)
        putc(buffer.sign);
    if(format_zero_padding && padding)
        printf_padding(putc, '0',(char)padding);
    if(format_upper_case) {
        strupr(buffer.digits);
    }
    printf_str(putc, buffer.digits);
    if(format_justify_left && !format_zero_padding && padding)
        printf_padding(putc, ' ',(char)padding);
}

// Print a string value using a specific format
// Handles justification and min length 
void printf_string(void (*putc)(char), char* str, struct printf_format_string format) {
    signed char padding = 0;
    if(format.min_length) {
        signed char len = (signed char)strlen(str);
        padding = (signed char)format.min_length  - len;
        if(padding<0) padding = 0;
    }
    if(!format.justify_left && padding)
        printf_padding(putc, ' ',(char)padding);
    printf_str(putc, str);
    if(format.justify_left && padding)
        printf_padding(putc, ' ',(char)padding);
}
