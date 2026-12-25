#pragma target(rt)
// Demonstrates problem with pointer to pointer

unsigned int** p1;
unsigned int** p2;

void main() {
#ifdef __RT__
    unsigned int* out = (unsigned int*)0x0400;
    unsigned int* in = (unsigned int*)0x0402;
    *in = 0x1234;
    p1 = &out;
    p2 = &in;
#endif
    **p1 = **p2;
}