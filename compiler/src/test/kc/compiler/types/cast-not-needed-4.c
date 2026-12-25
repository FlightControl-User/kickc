#pragma target(rt)
// Tests a cast that is not needed
// When assigning a char from an integer


void main() {
#ifdef __RT__
    // Keep the 2000-byte output clear of the program at $0801.
    char * screen = (char*)0x4000;
#else
    char * screen = (char*)0x0400;
#endif
    for(int i=-1000;i<1000;i++) {
        char c = i;
        *(screen++) = c;
    }

}
