#include "deploy_model.h"

#include <foo.p>

__export char* screen = (char*)0x0400;

void main() {

    if(*screen > 0) {
        foo();
    }
}