#pragma encoding(screencode_mixed)
#pragma var_model(zp)

 struct printf_buffer_number;
 #include <calc_asm.h>

__export char r = 5; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    asm {sei}
    clrscr();
    r = 10;
    r = plus(r, 2);
    r = plus(r, 4);
    asm {cli}
}