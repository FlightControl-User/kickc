// structure to hold operational variables to operate conio for the X16, and make it code efficient.

#include <cx16.h>

#define CONIO_TEXTCOLOR_DEFAULT WHITE; // The default text color
#define CONIO_BACKCOLOR_DEFAULT BLUE; // The default back color

struct CX16_CONIO {
    byte conio_screen_layer;
    char* conio_screen_text; // Base pointer to the tile map base of the conio screen.
    char conio_screen_bank; // Default screen of the CX16 emulator uses memory bank 0 for text.
    
    byte conio_screen_width; // Variable holding the screen width;
    byte conio_screen_height; // Variable holding the screen height; 
    word conio_map_width; // Variable holding the map width;
    word conio_map_height; // Variable holding the map height;
    byte conio_rowshift;
    word conio_rowskip;
    unsigned byte conio_display_cursor; // Is a cursor whown when waiting for input (0: no, other: yes)

};


void screenlayer(unsigned byte layer);