#pragma target(rt)
byte* SCREEN = (byte*)$400; // Exercise six nested countdown loops across three procedures with independent counters.

void main() {
    byte i=10;
    do {
        byte j=10;
        do {
            nest1();
        } while (--j>0);
    } while (--i>0);
}

void nest1() {
    byte i=10;
    do {
        byte j=10;
        do {
            nest2();
        } while (--j>0);
    } while (--i>0);
}

void nest2() {
    byte i=10;
    do {
        byte j=10;
        do {
            *SCREEN = j;
        } while (--j>0);
    } while (--i>0);
}
