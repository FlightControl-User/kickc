#pragma target(rt)
#pragma struct_model(classic)
// Check sizeof and word indexing when copying a 282-byte array from a local struct.
typedef struct {
	unsigned char header[282];
} bug;

char * SCREEN = (char*)0x0400;

void main() {
	bug b;
#ifdef __RT__
    // Exercise both pages of the local array with deterministic bytes.
    for(unsigned int j=0;j<sizeof b;j++)
        b.header[j] = (unsigned char)(j+1);
#endif
	for(unsigned int i=0;i<sizeof b;i++)
        SCREEN[i] = b.header[i];
}
