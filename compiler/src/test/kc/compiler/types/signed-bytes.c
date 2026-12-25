#pragma target(rt)
// Check the byte representation of signed values from -127 through 126.
void main() {
    byte* screen = (byte*)$400;
    byte j = 0;
    signed byte i = -127;
    while(i<127) {
        screen[j] = (byte)i;
        i++;
        j++;
    }

}