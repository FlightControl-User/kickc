#pragma target(rt)
// Check the low byte after adding a loop index to a large unsigned 32-bit value.

void main() {
    dword a = 4000000000;
    for( byte i: 0..100) {
        dword b = a + i;
        byte c = (byte) b;
        byte* const SCREEN = (char*)$400;
        SCREEN[i] = c;
    }
}