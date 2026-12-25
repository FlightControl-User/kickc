#pragma target(rt)
byte* SCREEN = (byte*)$400; // Exercise six nested countdown loops across three procedures with independent counters.

#ifdef __RT__
// Six nested loops still exercise a million stores under RT.
#define LOOP_COUNT 10
#else
#define LOOP_COUNT 100
#endif

void main() {
    byte i=LOOP_COUNT;
    do {
        byte j=LOOP_COUNT;
        do {
            nest1();
        } while (--j>0);
    } while (--i>0);
}

void nest1() {
    byte i=LOOP_COUNT;
    do {
        byte j=LOOP_COUNT;
        do {
            nest2();
        } while (--j>0);
    } while (--i>0);
}

void nest2() {
    byte i=LOOP_COUNT;
    do {
        byte j=LOOP_COUNT;
        do {
            *SCREEN = j;
        } while (--j>0);
    } while (--i>0);
}
