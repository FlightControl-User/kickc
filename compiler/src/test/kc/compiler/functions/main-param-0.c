#pragma target(rt)
// Test main() with parameters

#ifdef __RT__
#pragma data_seg(Result)
volatile byte RESULT[2];
#pragma data_seg(Data)
#endif

int main(int argc, char **argv) {
    char * SCREEN = (char*) 0x0400;
#ifdef __RT__
    int value = (int)*SCREEN;
    RESULT[0] = BYTE0(value);
    RESULT[1] = BYTE1(value);
    return value;
#else
    return (int)*SCREEN;
#endif
}
