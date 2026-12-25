#pragma target(c64)

#include "alphabet.t"
#include <alphabet-a.i>
#include <alphabet-b.i>
#include <alphabet-c.i>
#include <alphabet-d.i>
#include <alphabet-e.i>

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
