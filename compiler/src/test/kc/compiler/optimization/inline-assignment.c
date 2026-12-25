#pragma target(rt)
byte* const SCREEN = (char*)$400; // Check that a chained assignment stores the loop index and leaves the same value in a local.

void main() {
    byte a;
    for( byte i : 0..39) {
        SCREEN[i] = a = i;
        (SCREEN+80)[i] = a;
    }
}