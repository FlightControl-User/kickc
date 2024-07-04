#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(rand)

unsigned int seed = 12345; // Seed for our pseudo-random number generator

// Simple Xorshift pseudo-random number generator
unsigned int rand() {
    seed ^= seed << 13;
    seed ^= seed >> 17;
    seed ^= seed << 5;
    return seed;
}
