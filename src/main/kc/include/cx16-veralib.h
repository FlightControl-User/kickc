// Commander X16 VERA (Versatile Embedded Retro Adapter) Video and Audio Processor
// https://github.com/commanderx16/x16-docs/blob/master/VERA%20Programmer's%20Reference.md

// Author: Sven Van de Velde

#include <cx16-vera.h>

// --- VERA function encapsulation ---

volatile word  vera_mapbase_offset[2] = {0,0};
volatile byte  vera_mapbase_bank[2] = {0,0};
volatile dword vera_mapbase_address[2] = {0,0};

volatile word  vera_tilebase_offset[2] = {0,0};
volatile byte  vera_tilebase_bank[2] = {0,0};
volatile dword vera_tilebase_address[2] = {0,0};

volatile byte vera_layer_rowshift[2] = {0,0};
volatile word vera_layer_rowskip[2] = {0,0};

const byte vera_layer_hflip[2] = {0,0x04};
const byte vera_layer_vflip[2] = {0,0x08};


byte* vera_layer_config[2] = {VERA_L0_CONFIG, VERA_L1_CONFIG};
byte vera_layer_enable[2] = { VERA_LAYER0_ENABLE, VERA_LAYER1_ENABLE };

byte* vera_layer_mapbase[2] = {VERA_L0_MAPBASE, VERA_L1_MAPBASE};
byte* vera_layer_tilebase[2] = {VERA_L0_TILEBASE, VERA_L1_TILEBASE};
byte* vera_layer_vscroll_l[2] = {VERA_L0_VSCROLL_L, VERA_L1_VSCROLL_L};
byte* vera_layer_vscroll_h[2] = {VERA_L0_VSCROLL_H, VERA_L1_VSCROLL_H};
byte* vera_layer_hscroll_l[2] = {VERA_L0_HSCROLL_L, VERA_L1_HSCROLL_L};
byte* vera_layer_hscroll_h[2] = {VERA_L0_HSCROLL_H, VERA_L1_HSCROLL_H};

byte vera_layer_textcolor[2] = {WHITE, WHITE};
byte vera_layer_backcolor[2] = {BLUE, BLUE};

byte hscale[4] = {0,128,64,32};

// --- VERA addressing ---

inline void vera_vram_bank_offset(byte bank, word offset, byte incr);
inline void vera_vram_address0(dword bankaddr, byte incr);
inline void vera_vram_address1(dword bankaddr, byte incr);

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
void vera_layer_set_bitmap_mode( byte layer );
void vera_layer_set_tilemap_mode( byte layer );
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
void vera_cpy_bank_vram(dword bsrc, dword vdest, dword num );