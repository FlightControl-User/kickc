#pragma target(rt)
// Minimal struct - array of struct

struct Point {
    byte x;
    byte y;
};

#ifdef __RT__
// Both ranges include index 4.
struct Point points[5];
#else
struct Point points[4];
#endif

void main() {
    for( byte i: 0..4) {
        points[i].x = i;
        points[i].y = i+1;
    }
    byte* const SCREEN = (char*)0x0400;
    for( byte i: 0..4) {
        SCREEN[i] = points[i].x;
        (SCREEN+40)[i] = points[i].y;
    }
}
