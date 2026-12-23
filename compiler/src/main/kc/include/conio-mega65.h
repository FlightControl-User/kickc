/// @file
/// MEGA65 console in native and C64 modes.
#include <mega65.h>
#ifdef __MEGA65_C64__
#define CONIO_WIDTH 40
#else
#define CONIO_WIDTH 80
#endif
#include <conio-vic-colors.h>
