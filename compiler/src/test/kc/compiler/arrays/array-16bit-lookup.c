#pragma target(rt)
// Test KickC performance for 16-bit array lookup function from article "Optimizing C array lookups for the 6502"
// http://8bitworkshop.com/blog/compilers/2019/03/17/cc65-optimization.html

void main() {
    unsigned int* SCREEN = (unsigned int*)0x0400;
#ifdef __RT__
    // Distinct odd low bytes test truncation. An odd high byte tests the mask.
    for(unsigned int i : 0..127)
        arr16[i] = 0x81ff - (i << 1);
    // The last word starts at byte offset 256, beyond a scaled byte index.
    for(unsigned char idx : 0..128)
        SCREEN[(unsigned int)idx] = getValue(idx);
#else
    for(unsigned char idx : 0..128)
        SCREEN[idx] = getValue(idx);
#endif
}

unsigned int arr16[128];

unsigned int getValue(unsigned int index) {
    return (unsigned int)((arr16[index & 0x7f] & 0xff) >> 1);
}
