#pragma target(rt)
byte b[3] = "qwe!"; // Reject a string that exceeds the declared array length.

void main() {
    byte* SCREEN = (char*)$400;
    SCREEN[0] = b[0];
}