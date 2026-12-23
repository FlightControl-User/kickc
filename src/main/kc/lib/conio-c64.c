#pragma constructor_for(conio_c64_init, cputc, clrscr, cscroll)

// Set initial cursor position
void conio_c64_init() {
    // Position cursor at current line
    char * const BASIC_CURSOR_LINE = (char*)0xD6;
    char line = *BASIC_CURSOR_LINE;
    if(line>=CONIO_HEIGHT) line=CONIO_HEIGHT-1;
    gotoxy(0, line);
}
