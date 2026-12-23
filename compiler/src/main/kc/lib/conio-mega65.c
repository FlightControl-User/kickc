#include <6502.h>

#pragma constructor_for(conio_mega65_init, cputc, clrscr, cscroll)

// Enable 2K Color ROM
void conio_mega65_init() {
    // Disable BASIC/KERNAL interrupts
    SEI();
    // Map memory to BANK 0 : 0x00XXXX - giving access to I/O
    memoryRemap(0,0,0);
    // Enable the VIC 4
    *IO_KEY = 0x47;
    *IO_KEY = 0x53;
    // Enable 2K Color RAM
    *IO_BANK |= CRAM2K;
    // Position cursor at current line
    char * const BASIC_CURSOR_LINE = (char*)0xeb;
    char line = *BASIC_CURSOR_LINE+1;
    if(line>=CONIO_HEIGHT) line=CONIO_HEIGHT-1;
    gotoxy(0, line);
}

// Return true if there's a key waiting, return false if not
unsigned char kbhit (void) {
    // CIA#1 Port A: keyboard matrix columns and joystick #2
    char* const CIA1_PORT_A = (char*)0xdc00;
    // CIA#1 Port B: keyboard matrix rows and joystick #1.
    char* const CIA1_PORT_B = (char*)0xdc01;
    // Map CIA I/O
    *IO_BANK &= ~CRAM2K;
    // Read keyboard
    *CIA1_PORT_A = 0;
    unsigned char hit = ~*CIA1_PORT_B;
    // Map 2K Color RAM
    *IO_BANK |= CRAM2K;
    return hit;
}
