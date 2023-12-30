// Testing two libraries with zero-page for parameters.

#pragma encoding(screencode_mixed)
#pragma var_model(local_zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library
#pragma calling(__varcall)

#pragma var_model(zp)

struct data {
    char x1;
    char x2;
    char x3;
};


// The plus functions

char get_x(char i) {

    struct data x = {0,1,2};

    return ((char*)(&x))[i];
}

