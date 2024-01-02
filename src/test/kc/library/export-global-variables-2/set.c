#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma asm_library
#pragma calling(__varcall)

//#include <conio.h>

#define ARRAY_SIZE 10
#define DUMMY_SIZE 1024

struct set_array_s {
    char x[ARRAY_SIZE];
    char dummy[DUMMY_SIZE];
    char y[ARRAY_SIZE];
};

__asm_export char set_total = 10;
__asm_export struct set_array_s set_array;

char get_x(char idx) {
    return set_array.x[idx];
}

char get_y(char idx) {
    return set_array.y[idx];
}

void set_x(char idx, char n) {
    set_array.x[idx] = n;
}

void set_y(char idx, char n) {
    set_array.y[idx] = n;
}

char sum2(char idx) {
    char r = set_array.x[idx];
    idx++;
    r += set_array.y[idx];
    return r;
}
