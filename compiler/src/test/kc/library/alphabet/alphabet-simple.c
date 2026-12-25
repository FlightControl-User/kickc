#pragma target(rt)

#include "alphabet.t"

// Define the memory array starting at 0x8000
unsigned char *screen = (unsigned char *)SCREEN_START;

char letter_a(char c) {
    return c+1;
}

char letter_b(char c) {
    return letter_a(c)+1;
}

char letter_c(char c) {
    return letter_b(c)+1;
}

char letter_d(char c) {
    return letter_c(c)+1;
}

char letter_e(char c) {
    return letter_d(c)+1;
}

void main() {

    char letter = 0;
    *screen++ = letter_e(letter);
    *screen++ = letter_d(letter);
    *screen++ = letter_c(letter);
    *screen++ = letter_b(letter);
    *screen++ = letter_a(letter);
    *screen++ = letter_a(letter)+letter_b(letter);
}