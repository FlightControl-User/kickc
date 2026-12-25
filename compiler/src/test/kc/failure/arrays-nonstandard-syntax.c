#pragma target(rt)
// Reject an array declaration with the length before the variable name.

char[16] msg ="camelot";

char* const SCREEN = (char*)0x400;

void main() {
    for(char i=0;msg[i];i++)
        SCREEN[i] = msg1[i];
}