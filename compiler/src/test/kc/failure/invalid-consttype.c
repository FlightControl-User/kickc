#pragma target(rt)
void main() {
    signed byte b = -400; // Reject a constant outside the range of a signed byte.
    byte* SCREEN = (byte*)$400;
    *SCREEN = (byte)b;
}