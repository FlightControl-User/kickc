#pragma target(c64)
// Reject an ordinary function call to an interrupt handler.

byte* SCREEN = (char*)$400;

void main() {
    SCREEN[0]++;
    irq();
}

__interrupt void irq() {
    SCREEN[1]++;
}