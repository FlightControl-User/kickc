// Return true if there's a key waiting, return false if not
unsigned char kbhit(void) {
    // CIA#1 Port A: keyboard matrix columns and joystick #2
    char* const CIA1_PORT_A = (char*)0xdc00;
    // CIA#1 Port B: keyboard matrix rows and joystick #1.
    char* const CIA1_PORT_B = (char*)0xdc01;
    *CIA1_PORT_A = 0;
    return ~*CIA1_PORT_B;
}
