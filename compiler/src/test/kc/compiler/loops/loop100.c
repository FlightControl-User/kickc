#pragma target(rt)
// Check that an empty for loop leaves its counter at 100.
#pragma data_seg(Result)
volatile byte RESULT[1];
#pragma data_seg(Data)

void main() {
    byte i;
    for(i=0; i<100; i++) { }
    RESULT[0] = i;
}
