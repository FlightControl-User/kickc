#pragma target(rt)
#include "imported.c"
// Use the color constant and register address declared in an included source file.
void main() {
    byte* screen = (byte*)$400;
    *screen = 1;
    *BG_COLOR = RED;
}