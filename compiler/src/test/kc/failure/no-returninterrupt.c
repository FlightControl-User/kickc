#pragma target(c64)
// Reject an interrupt handler with a non-void return type.

byte* SCREEN = (char*)$400;

void main() {
    SCREEN[0]++;
}

__interrupt byte irq() {
    SCREEN[1]++;
    return 2;
}