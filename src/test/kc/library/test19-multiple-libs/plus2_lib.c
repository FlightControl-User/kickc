#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)

// The plus functions

unsigned long plus2(unsigned int r, unsigned char a, unsigned int b, unsigned long c, unsigned long d, unsigned int e) {
    return r + a + b + c + d + e;
}

