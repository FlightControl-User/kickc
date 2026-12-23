/// @file
/// VIC-20 console, including the 3K and 8K expansions.
#include <vic20.h>
#define CONIO_WIDTH 22
#define CONIO_HEIGHT 23
#ifndef CONIO_SCREEN_COLORS
#define CONIO_SCREEN_COLORS DEFAULT_COLORRAM
#endif
#ifndef CONIO_TEXTCOLOR_DEFAULT
#define CONIO_TEXTCOLOR_DEFAULT BLUE
#endif
#include <conio-cbm-shared.h>
