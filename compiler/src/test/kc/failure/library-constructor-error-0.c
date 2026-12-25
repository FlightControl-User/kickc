#pragma target(rt)
// Demonstrates Library Constructor Functionality
// Reject constructor_for without a target procedure.

#pragma constructor_for(my_init)

// Constructor
void my_init(void) {
}

char * const SCREEN = (char*)0x0400;

void main(void) {
}

