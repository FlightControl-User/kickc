/// @file
/// RT and RTX text consoles.
#ifndef __RT__
#error "Target platform must be RT"
#endif
#define CONIO_WIDTH 40
// The host clear-screen service only operates on the standard buffers.
#if !defined(CONIO_SCREEN_TEXT) && !defined(CONIO_SCREEN_COLORS)
#define CONIO_RT_CLRSCR
#endif
#ifndef CONIO_SCREEN_TEXT
#define CONIO_SCREEN_TEXT ((char*)0x0400)
#endif
#ifndef CONIO_SCREEN_COLORS
#define CONIO_SCREEN_COLORS ((char*)0xd800)
#endif
#ifndef CONIO_TEXTCOLOR_DEFAULT
#define CONIO_TEXTCOLOR_DEFAULT 14
#endif
#include <cbm.h>
#include <conio-vic-colors.h>
