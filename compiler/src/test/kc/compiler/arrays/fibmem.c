#pragma target(rt)
#ifdef __RT__
// Fifteen iterations write indices 2 through 16.
byte fibs[17];
#else
byte fibs[15];
#endif

void main() {
    fibs[0] = 0;
    fibs[1] = 1;
    byte i = 0;
    do {
        fibs[i+2] = fibs[i]+fibs[i+1];
    } while(++i<15);
}