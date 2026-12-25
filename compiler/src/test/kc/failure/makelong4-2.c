#pragma target(rt)
// Reject MAKELONG4 with three arguments. It requires four bytes.

void main() {
    unsigned long* const SCREEN = (unsigned int*)0x0400;
    *SCREEN = MAKELONG4(1, 2, 3);
}