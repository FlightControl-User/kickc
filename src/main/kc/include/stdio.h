/// @file
/// Functions for performing input and output.

#include <stddef.h>
#include <errno.h>
#include <printf.h>
#include <sprintf.h>

#if defined(__CX16__) // For the moment only supported for the CX16 ...
    #include <stdio-types.h>


    FILE *fopen(const char *path, const char *mode);
    int fclose(FILE *stream);
    unsigned int fgets(char *ptr, unsigned int size, FILE *stream);
    int ferror(FILE *stream);
    void perror(char* prefix);
#endif