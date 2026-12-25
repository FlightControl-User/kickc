#pragma target(rt)
byte b[]; // Reject an array with neither a declared size nor an initializer.

void main() {
    byte* SCREEN = (char*)$400;
    SCREEN[0] = b[0];
}
