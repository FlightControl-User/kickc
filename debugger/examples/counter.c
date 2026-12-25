#pragma target(rt)
// Write A through Z to the first row of the RT screen.
char * const screen = (char*)0x0400;
char * const colors = (char*)0xd800;
volatile char letter;
__mem __ma char code;

void main() {
    char i;
    *(char*)0xd021 = 0;
    // Clear the previous output if main is called again.
    for (i = 0; i < 250; i++) {
        screen[i] = 32;
        screen[250 + i] = 32;
        screen[500 + i] = 32;
        screen[750 + i] = 32;
    }
    for (i = 0; i < 26; i++) {
        letter = i + 1;
        code = letter;
        screen[i] = code;
        colors[i] = 1;
    }
}
