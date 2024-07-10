#include "alphabet.t"
#include <alphabet-a.p>
#include <alphabet-b.p>
#include <alphabet-c.p>
#include <alphabet-d.p>
#include <alphabet-e.p>

#pragma calling(__varcall)

unsigned char *screen = (unsigned char *)SCREEN_START;

void main() {
    char letter = 0;
    *screen++ = letter_e(letter);
    *screen++ = letter_d(letter);
    *screen++ = letter_c(letter);
    *screen++ = letter_b(letter);
    *screen++ = letter_a(letter);
    *screen++ = letter_a(letter)+letter_b(letter);

}