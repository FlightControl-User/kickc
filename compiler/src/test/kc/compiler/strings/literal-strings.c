#pragma target(rt)
// Tests literal strings with and without zero-termination

byte* const SCREEN = (char*)$400;

#ifdef __RT__
// The fourth byte distinguishes the unterminated string from the terminated one.
byte msgz[] = "cmlt"z;
#else
byte msgz[] = "cml"z;
#endif
byte msg[] = "cml";

void main() {
    for( byte i:0..3) {
        SCREEN[i] = msg[i];
        (SCREEN+40)[i] = msgz[i];
    }
}

