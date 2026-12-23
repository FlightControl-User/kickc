/// @file
/// PET 40-column and 80-column monochrome consoles.
#include <pet.h>
#define CONIO_WIDTH PET_SCREEN_WIDTH
#ifndef CONIO_TEXTCOLOR_DEFAULT
#define CONIO_TEXTCOLOR_DEFAULT WHITE
#endif
#include <conio-cbm-shared.h>

/// Read a character from the selected input channel using GETIN.
unsigned char getch(void);
