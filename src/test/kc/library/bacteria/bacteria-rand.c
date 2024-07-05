#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(rand)

__lib_export unsigned int seed = 0; // Seed for our pseudo-random number generator

// Simple Xorshift pseudo-random number generator
unsigned int rand() {
    seed ^= seed << 13;
    seed ^= seed >> 17;
    seed ^= seed << 5;
    seed++;
    *((char*)0x0400+38) = BYTE0(seed);
    *((char*)0x0400+39) = BYTE1(seed);
    return seed;
}
