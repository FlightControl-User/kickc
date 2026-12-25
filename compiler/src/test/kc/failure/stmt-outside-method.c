#pragma target(rt)
// Reject an assignment statement outside a function.
byte b=12;
b=b+1;

void main() {
    byte* screen = (byte*)$400;
    *screen = b;
}