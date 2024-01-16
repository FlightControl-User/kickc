#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library
#pragma calling(__varcall)

char plus1(char d) {
    d = d + 1;
    return d;
}

char plus2(char d) {
  d = d + 2;
    return plus1(d);
}

char plus3(char d) {
    d = d + 3;
    return plus2(d);
}

// char plus4(char d) {
//     return d+4;
// }

// char plus5(char d) {
//     return d+5;
// }
