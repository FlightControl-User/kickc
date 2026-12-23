/// @file
/// NES console.
#include <nes.h>
#include <conio-common.h>

#define CONIO_WIDTH 32
#define CONIO_HEIGHT 30
#ifndef CONIO_SCREEN_TEXT
#define CONIO_SCREEN_TEXT PPU_NAME_TABLE_0
#endif
