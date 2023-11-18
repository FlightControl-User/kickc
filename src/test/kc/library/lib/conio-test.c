typedef struct {
    unsigned char cursor_x;             ///< current cursor x-position
    unsigned char cursor_y;             ///< current cursor y-position
} cx16_conio_t;

cx16_conio_t __conio;


void gotoxy(unsigned char x, unsigned char y)
{
    __conio.cursor_x = (x>=1)?1:x;
    __conio.cursor_y = (y>=2)?2:y;
//    __conio.offset = __conio.offsets[y] + __conio.cursor_x << 1;
}

void cputs(const char* s) {
    __conio.cursor_x = (s==0)?1:2;
}

void cputsxy(unsigned char x, unsigned char y, const char* s) {
//    gotoxy(x, y);
    cputs(s);

}