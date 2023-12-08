/// clears the screen and moves the cursor to the upper left-hand corner of the screen.
extern __stackcall __library(conio) void clrscr(void);

/// Set the cursor to the specified position
extern __stackcall __library(conio) void gotoxy(unsigned char x, unsigned char y);

/// Return the X position of the cursor
extern __stackcall __library(conio) unsigned char wherex(void);

/// Return the Y position of the cursor
extern __stackcall __library(conio) unsigned char wherey(void);

/// Return the current screen size.
extern __stackcall __library(conio) void screensize(unsigned char* x, unsigned char* y);

/// Return the current screen size X width.
extern __stackcall __library(conio) char screensizex();

/// Return the current screen size Y height.
extern __stackcall __library(conio) char screensizey();

/// Output one character at the current cursor position. Scroll the screen if needed.
extern __stackcall __library(conio) void cputc(char c);

/// Move teh cursor to the start of the next line. Scroll the screen if needed.
extern __stackcall __library(conio) void cputln();

/// Move cursor and output one character
/// Same as "gotoxy (x, y); cputc (c);"
extern __stackcall __library(conio) void cputcxy(unsigned char x, unsigned char y, char c);

/// Output a NUL-terminated string at the current cursor position
extern __stackcall __library(conio) void cputs(const char* s);

/// Move cursor and output a NUL-terminated string
/// Same as "gotoxy (x, y); puts (s);"
extern __stackcall __library(conio) void cputsxy(unsigned char x, unsigned char y, const char* s);

/// Set the color for text output. The old color setting is returned.
extern __stackcall __library(conio) unsigned char textcolor(unsigned char color);

/// Set the color for the background. The old color setting is returned.
extern __stackcall __library(conio) unsigned char bgcolor(unsigned char color);

/// Set the color for the border. The old color setting is returned.
extern __stackcall __library(conio) unsigned char bordercolor(unsigned char color);

/// Return true if there's a key waiting, return false if not
extern __stackcall __library(conio) unsigned char kbhit (void);

/// If onoff is 1, a cursor is displayed when waiting for keyboard input.
/// If onoff is 0, the cursor is hidden when waiting for keyboard input.
/// The function returns the old cursor setting.
extern __stackcall __library(conio) unsigned char cursor(unsigned char onoff);

/// If onoff is 1, scrolling is enabled when outputting past the end of the screen
/// If onoff is 0, scrolling is disabled and the cursor instead moves to (0,0)
/// The function returns the old scroll setting.
extern __stackcall __library(conio) unsigned char scroll(unsigned char onoff);
