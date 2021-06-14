// Commander X16 VERA (Versatile Embedded Retro Adapter) Video and Audio Processor
// https://github.com/commanderx16/x16-docs/blob/master/VERA%20Programmer's%20Reference.md

// Author: Sven Van de Velde


#include <cx16-vera.h>

// --- VERA function encapsulation ---

enum vera_inc_dec {
    vera_inc_0 = 0,
    vera_inc_1 = 16,
    vera_inc_2 = 32,
    vera_inc_4 = 48,
    vera_inc_8 = 64,
    vera_inc_16 = 80,
    vera_inc_32 = 96,
    vera_inc_64 = 112,
    vera_inc_128 = 128,
    vera_inc_256 = 144,
    vera_inc_512 = 160,
    vera_inc_40 = 176,
    vera_inc_80 = 192,
    vera_inc_160 = 208,
    vera_inc_320 = 224,
    vera_inc_640 = 240,
    vera_dec_0 = 8,
    vera_dec_1 = 24,
    vera_dec_2 = 40,
    vera_dec_4 = 56,
    vera_dec_8 = 72,
    vera_dec_16 = 88,
    vera_dec_32 = 104,
    vera_dec_64 = 120,
    vera_dec_128 = 136,
    vera_dec_256 = 152,
    vera_dec_512 = 168,
    vera_dec_40 = 184,
    vera_dec_80 = 200,
    vera_dec_160 = 216,
    vera_dec_320 = 232,
    vera_dec_640 = 248
};

typedef char vera_bank;
typedef unsigned int vera_offset;

// --- VERA addressing ---

dword vera_ptr_to_address(byte bank, char* ptr);

inline void vera_vram_data0_address(dword bankaddr, enum vera_inc_dec inc_dec);
inline void vera_vram_data1_address(dword bankaddr, enum vera_inc_dec inc_dec);
inline void vera_vram_data0_bank_offset(vera_bank bank, vera_offset offset, enum vera_inc_dec inc_dec);
inline void vera_vram_data1_bank_offset(vera_bank bank, vera_offset offset, enum vera_inc_dec inc_dec);

// --- VERA active display management ---

inline void vera_display_set_scale_none();
inline void vera_display_set_scale_double();
inline void vera_display_set_scale_triple();
byte vera_display_get_hscale();
byte vera_display_get_vscale();
word vera_display_get_height();
word vera_display_get_width();

// --- VERA LAYERS ---

void vera_layer_set_config(byte layer, byte config);
byte vera_layer_get_config(byte layer);
void vera_layer_set_text_color_mode( byte layer, byte color_mode );
void vera_layer_set_bitmap_mode(byte layer );
void vera_layer_set_tilemap_mode(byte layer );
inline void vera_layer_set_width_32(byte layer);
inline void vera_layer_set_width_64(byte layer);
inline void vera_layer_set_width_128(byte layer);
inline void vera_layer_set_width_256(byte layer);
inline void vera_layer_set_height_32(byte layer);
inline void vera_layer_set_height_64(byte layer);
inline void vera_layer_set_height_128(byte layer);
inline void vera_layer_set_height_256(byte layer);
inline word vera_layer_get_width(byte layer);
inline word vera_layer_get_height(byte layer);
inline void vera_layer_set_color_depth_1BPP(byte layer);
inline void vera_layer_set_color_depth_2BPP(byte layer);
inline void vera_layer_set_color_depth_4BPP(byte layer);
inline void vera_layer_set_color_depth_8BPP(byte layer);
inline byte vera_layer_get_color_depth(byte layer);
inline void vera_layer_show(byte layer);
inline void vera_layer_hide(byte layer);
inline byte vera_layer_is_visible(byte layer);
void vera_layer_set_mapbase(byte layer, byte mapbase);
void vera_layer_set_mapbase_address(byte layer, dword mapbase_address);
byte vera_layer_get_mapbase(byte layer);
dword vera_layer_get_mapbase_address(byte layer);
byte vera_layer_get_mapbase_bank(byte layer);
word vera_layer_get_mapbase_offset(byte layer);
void vera_layer_set_tilebase(byte layer, byte tilebase);
void vera_layer_set_tilebase_address(byte layer, dword tilebase_address);
byte vera_layer_get_tilebase(byte layer);
dword vera_layer_get_tilebase_address(byte layer);
byte vera_layer_set_textcolor(byte layer, byte color);
byte vera_layer_get_textcolor(byte layer);
byte vera_layer_set_backcolor(byte layer, byte color);
byte vera_layer_get_backcolor(byte layer);
byte vera_layer_get_color(byte layer);
inline void vera_layer_set_horizontal_scroll(byte layer, word scroll);
inline void vera_layer_set_vertical_scroll(byte layer, word scroll);
byte vera_layer_get_rowshift(byte layer);
word vera_layer_get_rowskip(byte layer);
void vera_layer_mode_tile(byte layer, dword mapbase_address, dword tilebase_address, word mapwidth, word mapheight, byte tilewidth, byte tileheight, byte color_depth );
void vera_layer_mode_text(byte layer, dword mapbase_address, dword tilebase_address, word mapwidth, word mapheight, byte tilewidth, byte tileheight, word color_mode );
void vera_layer_mode_bitmap(byte layer, dword bitmap_address, word mapwidth, word color_depth );

// --- SPRITES ---

inline void vera_sprite_address(byte sprite, dword address);
inline void vera_sprite_ptr(byte sprite, char bank, void* ptr);
inline void vera_sprite_xy(byte sprite, word x, word y);
inline void vera_sprite_4bpp(byte sprite);
inline void vera_sprite_8bpp(byte sprite);
inline void vera_sprite_bpp(byte sprite, byte bpp);
inline void vera_sprite_hflip_on(byte sprite);
inline void vera_sprite_hflip_off(byte sprite);
void vera_sprite_hflip(byte sprite, byte hflip);
inline void vera_sprite_vflip_on(byte sprite);
inline void vera_sprite_vflip_off(byte sprite);
void vera_sprite_vflip(byte sprite, byte vflip);
inline void vera_sprite_disable(byte sprite);
inline void vera_sprite_zdepth_between_background_and_layer0(byte sprite);
inline void vera_sprite_zdepth_between_layer0_and_layer1(byte sprite);
inline void vera_sprite_zdepth_in_front(byte sprite);
void vera_sprite_zdepth(byte sprite, byte zdepth);
inline void vera_sprite_width_8(byte sprite);
inline void vera_sprite_width_16(byte sprite);
inline void vera_sprite_width_32(byte sprite);
inline void vera_sprite_width_64(byte sprite);
void vera_sprite_width(byte sprite, byte width);
inline void vera_sprite_height_8(byte sprite);
inline void vera_sprite_height_16(byte sprite);
inline void vera_sprite_height_32(byte sprite);
inline void vera_sprite_height_64(byte sprite);
void vera_sprite_height(byte sprite, byte height);
inline void vera_sprite_attributes_set(byte sprite, struct VERA_SPRITE sprite_attr);
inline void vera_sprite_attributes_get(byte sprite, struct VERA_SPRITE *sprite_attr);
inline void vera_sprite_palette_offset(byte sprite, byte palette_offset);
inline void vera_sprite_collision_mask(byte sprite, byte mask);
inline void vera_sprites_show();
inline void vera_sprites_hide();

inline void vera_sprites_collision_on();
inline void vera_sprites_collision_off();
inline char vera_sprite_is_collision();
inline void vera_sprite_collision_clear();

void vera_cpy_vram_vram(dword vsrc, dword vdest, dword num );
