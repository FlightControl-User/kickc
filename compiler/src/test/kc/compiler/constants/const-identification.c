#pragma target(rt)
byte* const plots = (byte*)$1000;
byte* const SCREEN = (byte*)$0400;

void main() {
    for(byte i : 0..39) {
       plots[i] = i;
       SCREEN[i] = 0;
    }
#ifdef __RT__
    // Two passes exercise repeated updates and leave a finite result for RT.
    for (byte pass = 0; pass < 2; pass++)
        line(0, 10);
#else
    do {
        line(0, 10);
    } while (true);
#endif
}

void line(byte x0, byte x1) {
    if(x0<x1) {
        for(byte x = x0; x<=x1; x++) {
            plot(x);
        }
    } else {
        plot(x0);
    }
}

void plot(byte x) {
    byte idx = plots[x];
    SCREEN[idx] = SCREEN[idx]+1;
}
