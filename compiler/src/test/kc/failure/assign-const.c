#pragma target(rt)
const byte prime = 7;

void main() {
    prime = 13; // Reject reassignment of the const variable prime.
    byte* screen = (byte*)$0400;
    *screen = prime;
}