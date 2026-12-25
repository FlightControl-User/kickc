#pragma target(rt)
void main() {
    byte b = get();
    byte* screen = (char*)$400;
}

byte get() { // Reject a non-void function that reaches its end without returning a value.
    byte b = 4;
}