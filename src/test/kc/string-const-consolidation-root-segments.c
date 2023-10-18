// Tests that multiple different identical strings are consolidated to a root variable

#pragma link("string-const-consolidation-root-segments.ld")

void main() {
    print1();
    print2();
}

#pragma data_seg(Data)
char* s = "string3";

#pragma data_seg(Test)
char* s1 = "string4";


#pragma data_seg(Data)
void print1() {
    print("string1");
    print("string2");
    print(s);
}

#pragma data_seg(Test)
void print2() {
    print("string1");
    print("string2");
    print(s1);
}

char* screen = (char*)0x400;

void print(char* s) {
    while(*s) {
        *screen++ = *s++;
    }
}
