
#pragma link("conio.ld")
#pragma encoding(petscii_mixed)
#pragma var_model(zp)
#pragma asm_library("conio")

#pragma zp_reserve(0x10..0xFF)

#pragma code_seg(CodeConIO)
#pragma data_seg(DataConIO)

#include <conio.h>
//#include <cx16-conio.h>

__export volatile void* funcs[] = {
    &clrscr,
    &gotoxy,
//    &wherex,
//    &wherey,
//    &screensize,
//    &screensizex,
//    &screensizey,
//    &cputc,
//    &cputln,
//    &cputcxy,
//    &cputs,
//    &cputsxy,
//    &textcolor,
//    &bgcolor,
//    &bordercolor,
//    &kbhit,
//    &cursor,
//    &scroll,
//    &screenlayer0,
//    &screenlayer1,
//    &cpeekc,
//    &cpeekcxy,
};
