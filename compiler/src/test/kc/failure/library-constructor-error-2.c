#pragma target(rt)
// Demonstrates Library Constructor Functionality
// Reject the constructor binding because the target procedure print is missing.

#pragma constructor_for(my_init, print)

char * const SCREEN = (char*)0x0400;

// Constructor
void my_init(void) {
}

void main(void) {
}

