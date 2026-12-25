/// @file
/// Select the console API and matching implementation for this target.
#if defined(__RT__)
#include <conio-rt.h>
#elif defined(__CBM2__)
#include <conio-cbm2.h>
#elif defined(__C64__)
#include <conio-c64.h>
#elif defined(__C128__)
#include <conio-c128.h>
#elif defined(__PLUS4__)
#include <conio-plus4.h>
#elif defined(__VIC20__)
#include <conio-vic20.h>
#elif defined(__MEGA65__)
#include <conio-mega65.h>
#elif defined(__NES__)
#include <conio-nes.h>
#elif defined(__ATARIXL__)
#include <conio-atarixl.h>
#elif defined(__CX16__)
#include <conio-cx16.h>
#elif defined(__PET__)
#include <conio-pet.h>
#else
#error "Target platform does not support conio.h"
#endif
