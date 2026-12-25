#pragma target(rt)
// Reject the nonconstant SPRITES_PTR initializer containing the undeclared QWE.

char* const SCREEN = (char*)0x0400;
char* const SPRITES_PTR = SCREEN + QWE;

void main() {
    SPRITES_PTR[0] = 0;
}
