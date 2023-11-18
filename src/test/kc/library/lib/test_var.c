
/** this test validates that constant candidates are considered as normal variables for exported procedure parameters */

#pragma link("test.ld")
#pragma encoding(petscii_mixed)
#pragma var_model(zp)
#pragma asm_library("test_implicit_const_var")
#pragma asm_export("test_implicit_const_var", __varcall, test, color)

//void main() {
//test();
//}

#pragma zp_reserve(0x80..0xFF)

const char BLUE = 6;

__export char testcolor = 0;

void __varcall test() {
    color(BLUE);
}

void __varcall color(char c) {
    testcolor = c;
}