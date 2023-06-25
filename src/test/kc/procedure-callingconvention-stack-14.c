// Test a procedure with calling convention stack
// Test size of the function return type is larger than the total size of the input parameters.

unsigned long* const SCREEN = (char*)0x0400;

void main(void) {
    SCREEN[0] = 0;
    // So this is a stack push type call, where the input parameters should be pushed after the push padding of the 2 extra bytes.
    SCREEN[0] = plus(2, 2);
}

unsigned long __stackcall plus(unsigned char a, unsigned char b) {
    unsigned long size = (unsigned long)(a+b);
    return size;
}
