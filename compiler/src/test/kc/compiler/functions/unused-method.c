#pragma target(rt)
void main() { // Check that an unused function can be removed while main still writes its result.
    byte* screen = (byte*)$400;
    screen[0] = 1;
}

byte sum(byte b1, byte b2) {
    return b1+b2;
}