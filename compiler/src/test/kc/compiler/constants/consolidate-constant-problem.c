#pragma target(rt)
byte* const screen = (byte*)$400; // Fold row offsets in both pointer arithmetic and array indexing in an unrolled loop.

void main() {
    inline for( byte j: 0..1) {
	    *(screen+40*j+39) = 0;
	    screen[40*j+37] = 0;
    }
}