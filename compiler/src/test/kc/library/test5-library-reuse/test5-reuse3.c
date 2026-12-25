#pragma target(c64)

#include "deploy_model.h"

#include "calc-lib.i"

__export char* screen = (char*)0x0400;

void main() {

    char r;

    screen = (char*)0x0400;

    for(char i=0; i<3; i++) {
        char a = i+1;
        r = plus(a+1, i-a);
        *screen++ = r-a;
    }

    for(char i=0; i<3; i++) {
        char a = i+1;
        char b = i-a;
        r = plus(a, b);
        r = r + min(a,b);
        *screen++ = r-b+a;
    }
}
