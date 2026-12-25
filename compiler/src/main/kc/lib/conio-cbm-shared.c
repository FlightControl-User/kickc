// Shared implementation for memory-mapped text screens, including monochrome PET.
// This requires the following constants to be defined
// - CONIO_WIDTH - The screen width
// - CONIO_HEIGHT - The screen height
// - CONIO_SCREEN_TEXT - The text screen address
// - CONIO_SCREEN_COLORS - Optional color screen address
// - CONIO_TEXTCOLOR_DEFAULT - The default text color

#include <string.h>

// The number of bytes on the screen
#define CONIO_BYTES CONIO_HEIGHT*CONIO_WIDTH

// Most targets have directly addressable video RAM. On the 6509 these
// accesses must switch the indirect bank for the duration of a transfer.
#ifdef __CBM2__
#define CONIO_STORE(line, col, value) cbm2_poke(15, (unsigned int)(line) + (col), value)
void conio_shift_rows(unsigned int address, char fill) {
    unsigned int offset;
    for(offset = 0; offset < CONIO_BYTES - CONIO_WIDTH; offset++)
        cbm2_poke(15, address + offset, cbm2_peek(15, address + offset + CONIO_WIDTH));
    for(; offset < CONIO_BYTES; offset++)
        cbm2_poke(15, address + offset, fill);
}
#else
#define CONIO_STORE(line, col, value) line[col] = value
#endif

// The current cursor x-position
char conio_cursor_x = 0;
// The current cursor y-position
char conio_cursor_y = 0;
// The current text cursor line start
char *conio_line_text = CONIO_SCREEN_TEXT;

#ifdef CONIO_SCREEN_COLORS
// The current color cursor line start
char *conio_line_color = CONIO_SCREEN_COLORS;
#endif

// The current text color
char conio_textcolor = CONIO_TEXTCOLOR_DEFAULT;
// Is a cursor whown when waiting for input (0: no, other: yes)
char conio_display_cursor = 0;
// Is scrolling enabled when outputting beyond the end of the screen (1: yes, 0: no).
// If disabled the cursor just moves back to (0,0) instead
char conio_scroll_enable = 1;

// clears the screen and moves the cursor to the upper left-hand corner of the screen.
void clrscr(void) {
#ifdef CONIO_RT_CLRSCR
    cbm_k_clrscr(conio_textcolor);
#else
    char* line_text = CONIO_SCREEN_TEXT;
    #ifdef CONIO_SCREEN_COLORS
    char* line_cols = CONIO_SCREEN_COLORS;
    #endif
    for( char l=0;l<CONIO_HEIGHT; l++ ) {
        for( char c=0;c<CONIO_WIDTH; c++ ) {
            CONIO_STORE(line_text, c, ' ');
    #ifdef CONIO_SCREEN_COLORS
            CONIO_STORE(line_cols, c, conio_textcolor);
    #endif
        }
        line_text += CONIO_WIDTH;
    #ifdef CONIO_SCREEN_COLORS
        line_cols += CONIO_WIDTH;
    #endif
    }
#endif
    conio_cursor_x = 0;
    conio_cursor_y = 0;
    conio_line_text = CONIO_SCREEN_TEXT;
    #ifdef CONIO_SCREEN_COLORS
    conio_line_color = CONIO_SCREEN_COLORS;
    #endif
}

// Set the cursor to the specified position
void gotoxy(unsigned char x, unsigned char y) {
    if(y>CONIO_HEIGHT) y = 0;
    if(x>=CONIO_WIDTH) x = 0;
    conio_cursor_x = x;
    conio_cursor_y = y;
    unsigned int line_offset = (unsigned int)y*CONIO_WIDTH;
    conio_line_text = CONIO_SCREEN_TEXT + line_offset;
    #ifdef CONIO_SCREEN_COLORS
    conio_line_color = CONIO_SCREEN_COLORS + line_offset;
    #endif
}

// Return the current screen size.
void screensize(unsigned char* x, unsigned char* y) {
    *x = CONIO_WIDTH;
    *y = CONIO_HEIGHT;
}

// Return the current screen size X width.
inline char screensizex() {
    return CONIO_WIDTH;
}

// Return the current screen size Y height.
inline char screensizey() {
    return CONIO_HEIGHT;
}

// Return the X position of the cursor
inline unsigned char wherex(void) {
    return conio_cursor_x;
}

// Return the Y position of the cursor
inline unsigned char wherey(void) {
    return conio_cursor_y;
}

// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
void cputc(char c) {
    if(c=='\n') {
        cputln();
    } else {
        CONIO_STORE(conio_line_text, conio_cursor_x, c);
        #ifdef CONIO_SCREEN_COLORS
        CONIO_STORE(conio_line_color, conio_cursor_x, conio_textcolor);
        #endif
        if(++conio_cursor_x==CONIO_WIDTH)
            cputln();
    }
}

// Print a newline
void cputln() {
    conio_line_text +=  CONIO_WIDTH;
    #ifdef CONIO_SCREEN_COLORS
    conio_line_color += CONIO_WIDTH;
    #endif
    conio_cursor_x = 0;
    conio_cursor_y++;
    cscroll();
}

// Scroll the entire screen if the cursor is beyond the last line
void cscroll() {
    if(conio_cursor_y==CONIO_HEIGHT) {
        if(conio_scroll_enable) {
            #ifdef __CBM2__
            conio_shift_rows(CBM2_SCREEN, ' ');
            #ifdef CONIO_SCREEN_COLORS
            conio_shift_rows(CBM2_COLOR, conio_textcolor);
            #endif
            #else
            memcpy(CONIO_SCREEN_TEXT, CONIO_SCREEN_TEXT+CONIO_WIDTH, CONIO_BYTES-CONIO_WIDTH);
            #ifdef CONIO_SCREEN_COLORS
            memcpy(CONIO_SCREEN_COLORS, CONIO_SCREEN_COLORS+CONIO_WIDTH, CONIO_BYTES-CONIO_WIDTH);
            #endif
            memset(CONIO_SCREEN_TEXT+CONIO_BYTES-CONIO_WIDTH, ' ', CONIO_WIDTH);
            #ifdef CONIO_SCREEN_COLORS
            memset(CONIO_SCREEN_COLORS+CONIO_BYTES-CONIO_WIDTH, conio_textcolor, CONIO_WIDTH);
            #endif
            #endif
            conio_line_text -= CONIO_WIDTH;
            #ifdef CONIO_SCREEN_COLORS
            conio_line_color -= CONIO_WIDTH;
            #endif
            conio_cursor_y--;
        } else {
            gotoxy(0,0);
        }
    }
}


// Output a NUL-terminated string at the current cursor position
void cputs(const char* s) {
    char c;
    while(c=*s++)
        cputc(c);
}

// Move cursor and output one character
// Same as "gotoxy (x, y); cputc (c);"
void cputcxy(unsigned char x, unsigned char y, char c) {
    gotoxy(x, y);
    cputc(c);
}

// Move cursor and output a NUL-terminated string
// Same as "gotoxy (x, y); puts (s);"
void cputsxy(unsigned char x, unsigned char y, const char* s) {
    gotoxy(x, y);
    cputs(s);
}

// Set the color for text output. The old color setting is returned.
unsigned char textcolor(unsigned char color) {
    #ifdef CONIO_SCREEN_COLORS
    char old = conio_textcolor;
    conio_textcolor = color;
    return old;
    #else
    return WHITE;
    #endif
}

// If onoff is 1, a cursor is displayed when waiting for keyboard input.
// If onoff is 0, the cursor is hidden when waiting for keyboard input.
// The function returns the old cursor setting.
unsigned char cursor(unsigned char onoff) {
    char old = conio_display_cursor;
    conio_display_cursor = onoff;
    return old;
}

// If onoff is 1, scrolling is enabled when outputting past the end of the screen
// If onoff is 0, scrolling is disabled and the cursor instead moves to (0,0)
// The function returns the old scroll setting.
unsigned char scroll(unsigned char onoff) {
    char old = conio_scroll_enable;
    conio_scroll_enable = onoff;
    return old;
}
