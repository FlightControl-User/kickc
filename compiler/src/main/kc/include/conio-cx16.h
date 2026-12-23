/// @file
/// Commander X16 console and VERA text layers.
#ifndef __CX16__
#error "Target platform must be CX16"
#endif

#include <conio-common.h>
#include <cx16.h>

#ifndef CONIO_TEXTCOLOR_DEFAULT
#define CONIO_TEXTCOLOR_DEFAULT WHITE
#endif
#ifndef CONIO_BACKCOLOR_DEFAULT
#define CONIO_BACKCOLOR_DEFAULT BLUE
#endif

/// Select the VERA text layer used for console output.
void screenlayer0(void);
void screenlayer1(void);

/// Read a character at the cursor or a specified position.
unsigned char cpeekc(void);
unsigned char cpeekcxy(unsigned char x, unsigned char y);

/// Enable wrapping at the map edge for this layer. Return the previous setting.
unsigned char hscroll(unsigned char onoff);
