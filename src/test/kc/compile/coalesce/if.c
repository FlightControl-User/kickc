
__export char p = *((char*)0x400);
__export char a = *((char*)0x401);
__export char b = *((char*)0x402);
__export char r;

void main() {
    r = calc(a, b, p);
}

char calc(char a, char b, char p) {

    char x, y;

    if(a<b) {
        x = 12;
        y = b;

    } else {
        x = 42+b;
        y = a;
    }

    return x+a+p;

}