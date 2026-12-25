/// @file
/// Screen and color RAM are in the system bank, outside the C address space.
#include <cbm2.h>
#define CONIO_WIDTH CBM2_COLUMNS
#define CONIO_SCREEN_TEXT ((char*)CBM2_SCREEN)
#define CONIO_TEXTCOLOR_DEFAULT 1
#define WHITE 1
#define BLACK 0
#ifdef __CBM510__
#define CONIO_SCREEN_COLORS ((char*)CBM2_COLOR)
#endif
#include <conio-cbm-shared.h>
unsigned char getch(void);
