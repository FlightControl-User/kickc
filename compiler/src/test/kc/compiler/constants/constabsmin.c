#pragma target(rt)
byte* const SCREEN = (byte*)$0400; // Store a byte through a constant pointer to an absolute address.

void main() {
    *SCREEN = 1;
}