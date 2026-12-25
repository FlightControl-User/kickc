#pragma target(rt)
// Check that continue preserves spaces while other screen bytes are incremented.

byte* const SCREEN = (char*)$400;

void main() {
    for( byte i: 0..40*6) {
        if(SCREEN[i]==' ')
            continue;
        SCREEN[i]++;
    }
}