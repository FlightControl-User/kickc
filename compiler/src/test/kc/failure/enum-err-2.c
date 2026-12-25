#pragma target(rt)
// Reject an enum value initialized from a variable instead of a constant.

byte val;

enum State {
        OFF,
        ON = val
};

void main() {
    enum State state = ON;
    byte* const SCREEN = (char*)0x0400;
    *SCREEN = state;
}

