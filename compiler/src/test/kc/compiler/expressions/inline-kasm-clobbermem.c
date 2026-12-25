#pragma target(rt)
// Demonstrate problem with inline kasm clobbering memory
// And the ASM peephole optimizer not realizing this

void main() {
#ifdef __RT__
    // Keep the hard-coded store and the named variable aliased in every mode.
    __ma __address(0x02) char tile = 0;
#else
    __ma char tile = 0;
#endif
    char * const SCREEN = (char*)0x0400;
    for(char i=0;i<10;i++) {
        kickasm(uses tile, clobbers "A") {{
            lda #4
            sta tile
            lda #2
            sta $02
        }}
        SCREEN[i] = tile;
    }
}