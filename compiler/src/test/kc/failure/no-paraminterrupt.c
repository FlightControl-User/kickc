#pragma target(c64)
// Reject an interrupt handler with a parameter.

byte* SCREEN = (char*)$400;

void main() {
    SCREEN[0]++;
}

__interrupt void irq(byte b) {
    SCREEN[1]++;
}