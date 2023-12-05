#pragma zp_reserve(0..1, 4..255)

__export char p = *((char*)0x400);
__export char a = *((char*)0x401);
__export char b = *((char*)0x402);
__export char r;
__export char* ptr = ((char*)p);

void main() {
    ptr = (char*)calc_ptr(ptr, a);
    r = r + calc(ptr, b, p);
}

char calc(char* ptr, char v, char p) {
    char x, y;
    for(char i=0; i<=200; i++) {
        x += i + v;
    }
    return x+v+p;
}

char* calc_ptr(char* ptr, char i) {
    return ptr+i*2;
}