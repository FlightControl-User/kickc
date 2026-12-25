#pragma target(c64)
// Build for C64 with -g. Watch the VIC-II sprite, SID and raster in KickC-Debug.
volatile char* const vic = (char*)0xd000;
volatile char* const sid = (char*)0xd400;
char* const sprite = (char*)0x0340;
char* const pointers = (char*)0x07f8;
volatile char xpos;

void main() {
    // A three-colour sprite in the cassette buffer.
    for (char row = 0; row < 63; row += 3) {
        sprite[row] = 0x55;
        sprite[row + 1] = 0xaa;
        sprite[row + 2] = 0xff;
    }
    pointers[0] = 13;
    vic[1] = 135;
    vic[0x1c] = 1;
    vic[0x25] = 3;
    vic[0x26] = 7;
    vic[0x27] = 10;
    vic[0x15] = 1;

    // Voice one, sawtooth with a sustained envelope.
    sid[0x18] = 10;
    sid[5] = 0x24;
    sid[6] = 0xb5;
    sid[4] = 0x21;

    xpos = 48;
    while (1) {
        while (vic[0x12] != 200) {}
        vic[0] = xpos;
        sid[1] = 12 + (xpos >> 4);
        if (++xpos == 240) xpos = 48;
        while (vic[0x12] == 200) {}
    }
}
