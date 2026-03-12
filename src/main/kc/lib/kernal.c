#include <kernal.h>

#if defined(__C64__) || defined(__C128__) || defined(__VIC20__) || defined(__PLUS4__) || defined(__PET8032__) || defined(__CX16__)
#define KERNAL_COMPILE_C64_IMPL
#include "c64-kernal.c"
#endif