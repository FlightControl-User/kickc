#pragma target(rt)
// Shift a byte constant left by counts from zero through seven.

void main() {
    byte* screen = (char*)$400;
    for( byte b: 0..7) {
        screen[b] = $55 << b;
    }

}