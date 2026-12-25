#pragma target(rt)
// Reject a char return type for main(), which must return int or void.

char main(int argc, char **argv) {

}