#include "deploy_model.h"

#pragma asm_library("calc")
#pragma asm_export(plus, min)

#pragma calling(__phicall)

unsigned char plus(unsigned char a, unsigned char b) {
    return a+b;
}

unsigned char min(unsigned char a, unsigned char b) {
    unsigned char r = a-b;
    return r;
}
