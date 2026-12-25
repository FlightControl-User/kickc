#pragma target(rt)
void main() { // Check that the compiler keeps the comment attached to the loop.
    byte* const SCREEN = (char*)$400;
    // Do some sums
    for(byte b: 0..10 ) {
        SCREEN[b] = 'a';
    }
}

