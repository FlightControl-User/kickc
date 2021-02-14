// Example program for the Commander X16

#pragma link("cx16-bankload.ld")

#pragma zp_reserve(0x01, 0x02, 0x80..0xFF)

#include <cx16.h>
#include <cx16-veralib.h>
#include <kernal.h>
#include <6502.h>
#include <conio.h>
#include <printf.h>
#include <stdio.h>

#pragma data_seg(Palette)
export char* PALETTE;

#pragma data_seg(Sprite)
export char SPRITE_PIXELS[] = kickasm(resource "ship.png") {{
    .var pic = LoadPicture("ship.png")
    // palette: rgb->idx
    .var palette = Hashtable()
    // RGB value for each palette index
    .var palList = List()
    // Next palette index
    .var nxt_idx = 0;
    // Extract palette while outputting pixels as palete index values
    .for (var y=0; y<64; y++) {
        .for (var x=0;x<64; x++) {
            // Find palette index (add if not known)
            .var rgb = pic.getPixel(x,y);
            .var idx = palette.get(rgb)
            .if(idx==null) {
                .eval idx = nxt_idx++;
                .eval palette.put(rgb,idx);
                .eval palList.add(rgb)
            }
        }
    }
    .if(nxt_idx>16) .error "Image has too many colours "+nxt_idx

    .segment Palette
    .for(var i=0;i<16;i++) {
        .var rgb = palList.get(i)
        .var red = floor(rgb / [256*256])
        .var green = floor(rgb/256) & 255
        .var blue = rgb & 255
        // bits 4-8: green, bits 0-3 blue
        .byte green&$f0  | blue/16
        // bits bits 0-3 red
        .byte red/16
    }

    .segment Sprite
    .for (var y=0; y<64; y++) {
        .for (var x=0;x<64; x+=2) {
            // Find palette index (add if not known)
            .var rgb = pic.getPixel(x,y);
            .var idx1 = palette.get(rgb)
            .if(idx1==null) {
                .printnow "unknown rgb value!"
            }
            // Find palette index (add if not known)
            .eval rgb = pic.getPixel(x+1,y);
            .var idx2 = palette.get(rgb)
            .if(idx2==null) {
                .printnow "unknown rgb value!"
            }
            .byte idx1*16+idx2;
        }
    }
}};

#pragma data_seg(Data)





void main() {

    vera_layer_set_text_color_mode( 1, VERA_LAYER_CONFIG_16C );
    screenlayer(1);
    clrscr();
    printf("\n\nsprite banked file load and display demo.\n");
    textcolor(YELLOW);
    gotoxy(1,20);
    printf("press a key");

    const dword BANK_PALETTE = 0x12000; // Load in bank 9.
    const dword BANK_SPRITE = 0x16000; // Load in bank 11.

    const dword VRAM_SPRITE = 0x10000; // Load in bank 9.

    char status = cx16_load_ram_banked(1, 8, 0, "SPRITE", BANK_SPRITE );
    if(status!=0xff) printf("error file SPRITE = %x", status);
    status = cx16_load_ram_banked(1, 8, 0, "PALETTE", BANK_PALETTE );
    if(status!=0xff) printf("error file PALETTE = %x", status);

    memcpy_bank_to_vram(VERA_PALETTE+32, BANK_PALETTE, 32);
    memcpy_bank_to_vram(VRAM_SPRITE, BANK_SPRITE, 64*32); // 4bpp, so only 64*64/2 (2 pixels per byte).

    vera_sprite_address(0, VRAM_SPRITE);
    vera_sprite_4bpp(0);
    vera_sprite_xy(0,100,100);
    vera_sprite_HFlip_off(0);
    vera_sprite_VFlip_on(0);
    vera_sprite_width_64(0);
    vera_sprite_height_64(0);
    vera_sprite_zdepth_in_front(0);
    vera_sprite_palette_offset(0,1); // The palette is loaded at +1 (0+32), as each palette block is 32 bytes;

    // Enable sprites
    vera_sprite_on();
    while(!kbhit());

    vera_sprite_VFlip_off(0);
    while(!kbhit());

    vera_sprite_off();
    while(!kbhit());

    clrscr();
}
