// Testing two libraries with zero-page for parameters.

#pragma encoding(screencode_mixed)
#pragma var_model(local_zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library
#pragma calling(__varcall)

#pragma var_model(zp)

struct data {
    char y1;
    char y2;
    char y3;
};

struct data y = {128,129,130};



// The plus functions

char get_y(char i) {

    return ((char*)(&y))[i];
}

