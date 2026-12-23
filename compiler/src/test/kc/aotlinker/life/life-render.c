#include "deploy_model.h"
#include "life.t"
#include "life-pack.i"
#include "life-glyph.i"

#pragma lib_configure
#pragma lib_export(life_render_to_0400)

void life_render_to_0400(const unsigned char* grid) {
    unsigned char* screen = (unsigned char*)SCREEN_START;
    unsigned char cy;
    for(cy = 0; cy < CHAR_H; cy++) {
        unsigned char cx;
        for(cx = 0; cx < CHAR_W; cx++) {
            unsigned char nibble = life_quad_nibble(grid, cx, cy);
            *screen++ = life_glyph_from_nibble(nibble);
        }
    }
}

