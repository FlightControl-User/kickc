/// @file
/// Atari XL console.
#include <atari-xl.h>
#include <conio-common.h>

#define CONIO_WIDTH 40
#define CONIO_HEIGHT 24

/// Set reverse video and return the previous setting.
unsigned char revers(unsigned char onoff);
/// Clear the keyboard buffer.
inline void clrkb(void);
