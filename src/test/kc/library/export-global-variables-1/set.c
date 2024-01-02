#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma asm_library
#pragma calling(__varcall)

__export __asm_export char set_total = 10;
__export __asm_export char set_array[10] = {0,1,2,3,4,5,6,7,8,9};

char get(char idx) {
    return set_array[idx];
}

void set(char idx, char n) {
    set_array[idx] = n;
}

char sum2(char idx, char n) {
    char r = set_array[idx];
    idx++;
    r += set_array[idx];
    return r;
}
