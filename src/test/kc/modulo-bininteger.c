volatile char base = 255;

const char mod = 0b0010000; // 32;
const char a1 = 0b001000; // 16;

volatile __export char test = 0x55;
char aaaa = $aa;

__align($100) char aligned[100];
__align(0x100) char aligned2[100];
__align(0xf00) char aligned3[100];

#pragma zp(0x10..0x20, 0x14)

#define TEST 1

#ifdef TEST
    volatile char define_test = 1;
#endif

void main() {
    test = (char)0b101010101;
    test = (char)0B101010101;
    test = (char)0b010101010;
    test = (char)0B010101010;
    test = (char)101010100;
    test = (char)010101010;
    test = (char)0123456789;
    test = (char)0x1001;
    test = (char)0X1001;
    test = (char)0xabcdef;
    test = (char)0xabcdef;
    test = (char)$0abcdef;
    test = (char)$0abcd;
    test = (char)0xabcdef;
    test = (char)0Xabcdef;
    test=base%64;
    test=base %64;
    test=base % 64;
    test=base %%1000;
    test=base %%10000;
    test=base%%1000;
    test=base%%10000;
    test=base % 0b1000;
    test=base % 0b10000;
    test=base%mod;
    test=base%a1;
    test=base%1;
    test=base%16;
    test=base%8;
    test=base%4;
}
