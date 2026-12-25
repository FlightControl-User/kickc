#pragma target(rt)
void main() {
    byte* SCREEN  = (byte*)$400;
    for( register(X) byte x: 0..100 ) {
        for( register(X) byte y: 0..100 ) { // Reject two live loop counters bound to the same X register.
            SCREEN[x] = y;
        }
    }
}
