#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)

// The plus functions

unsigned long plus2(unsigned long a, char p) {
    return a + p;
}

