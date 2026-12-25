#pragma target(rt)
// Check that continue skips spaces and the while condition still advances the index.

byte* const SCREEN = (char*)$400;

void main() {
    byte i=0;
    while(++i<40*6) {
        if(SCREEN[i]==' ')
            continue;
        SCREEN[i]++;
    }
}