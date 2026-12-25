#pragma target(rt)
byte b[3] = { 1, 2, 3, 4, 5 }; // Reject five initializers for a three-byte array.

void main() {
    byte* SCREEN = (char*)$400;
    SCREEN[0] = b[0];
}