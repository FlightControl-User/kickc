#pragma target(rt)
// Test declarations of variables
// Reject the use of extern SCREEN without a definition.

// The definition
extern char * const SCREEN;

//Second definition
char idx;

// And a little code using them
void main() {
    SCREEN[idx++] = 'c';
    SCREEN[idx++] = 'm';
    SCREEN[idx++] = 'l';
}







