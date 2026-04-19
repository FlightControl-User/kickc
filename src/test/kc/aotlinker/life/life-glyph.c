#include "deploy_model.h"

#pragma lib_configure
#pragma lib_export(life_glyph_from_nibble)

// PETSCII/screencode block-style lookup indexed by TL|TR<<1|BL<<2|BR<<3.
// The exact glyph bytes are fixed to keep output deterministic across runs.
const unsigned char LIFE_GLYPHS[16] = {
    0x20, 0x6c, 0x7e, 0x70,
    0x7b, 0x61, 0x76, 0x6f,
    0x7c, 0x7a, 0x75, 0x6d,
    0x62, 0x77, 0x6e, 0xa0
};

unsigned char life_glyph_from_nibble(unsigned char nibble) {
    return LIFE_GLYPHS[nibble & 0x0f];
}

