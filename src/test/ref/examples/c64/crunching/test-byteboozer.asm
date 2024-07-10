  // Commodore 64 PRG executable file - with the cruncher plugin enabled
.plugin "se.triad.kickass.CruncherPlugins"
.file [name="test-byteboozer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example showing how to crunch and decrunch part of a file using the KickAss Cruncher Plugins
// ByteBoozer example
// https://github.com/p-a/kickass-cruncher-plugins
  // Global constants and variables

    // constants
  /// The offset of the sprite pointers from the screen start address
  .label OFFSET_SPRITE_PTRS = $3f8
  .label GREEN = 5
  .label OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE = $15
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400
  // Address to decrunch the sprite to
  .label SPRITE = $2000
  // The sprite pointers
  .label SPRITES_PTR = DEFAULT_SCREEN+OFFSET_SPRITE_PTRS

    // variables

    // code segment
.segment Code
  // byteboozer_decrunch
// Decrunch crunched data using ByteBoozer
// - crunched: Pointer to the start of the crunched data
// void byteboozer_decrunch(__zp(2) char * volatile crunched)
byteboozer_decrunch: {

    // constants

    // variables

  .label crunched = 2
    // asm { ldycrunched ldxcrunched+1 jsrb2.Decrunch  }
  ldy crunched
  ldx crunched+1
  jsr b2.Decrunch
  // byteboozer_decrunch::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toSpritePtr1_return = SPRITE/$40

    // variables

    // [0] byteboozer_decrunch::crunched = CRUNCHED_SPRITE -- pbuz1=pbuc1 
  lda #<CRUNCHED_SPRITE
  sta.z byteboozer_decrunch.crunched
  lda #>CRUNCHED_SPRITE
  sta.z byteboozer_decrunch.crunched+1
  // [1] call byteboozer_decrunch
  // Decrunch sprite file into memory
  jsr byteboozer_decrunch
  // main::@2
  // [2] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE) = 1 -- _deref_pbuc1=vbuc2 
  // Show the loaded sprite on screen
  lda #1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE
  // [3] phi from main::@2 to main::toSpritePtr1 [phi:main::@2->main::toSpritePtr1]
  // main::toSpritePtr1
  // main::@1
  // [4] *SPRITES_PTR = main::toSpritePtr1_return#0 -- _deref_pbuc1=vbuc2 
  lda #toSpritePtr1_return
  sta SPRITES_PTR
  // [5] *SPRITES_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta SPRITES_COLOR
  // [6] *SPRITES_XPOS = $15 -- _deref_pbuc1=vbuc2 
  lda #$15
  sta SPRITES_XPOS
  // [7] *SPRITES_YPOS = $33 -- _deref_pbuc1=vbuc2 
  lda #$33
  sta SPRITES_YPOS
  // main::@return
  // [8] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
// The byteboozer decruncher
BYTEBOOZER:
.const B2_ZP_BASE = $fc
    #import "byteboozer_decrunch.asm"

.segment Data
// Array with crunched data created using inline kickasm
CRUNCHED_SPRITE:
.modify B2() {
	    .pc = SPRITE
        .var pic = LoadPicture("sprite.png", List().add($000000, $ffffff))
        .for (var y=0; y<21; y++)
            .for (var x=0;x<3; x++)
                .byte pic.getSinglecolorByte(x,y)
    }


