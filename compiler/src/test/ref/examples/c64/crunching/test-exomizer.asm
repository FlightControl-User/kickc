  // Commodore 64 PRG executable file - with the cruncher plugin enabled
.plugin "se.triad.kickass.CruncherPlugins"
.file [name="test-exomizer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example showing how to crunch and decrunch part of a file using the KickAss Cruncher Plugins
// Exomizer Example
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
  .label SPRITES_PTR = DEFAULT_SCREEN+OFFSET_SPRITE_PTRS

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toSpritePtr1_return = SPRITE/$40

    // variables

    // kickasm() {{ :EXO_DECRUNCH(CRUNCHED_SPRITE_END)      }}
  // Decrunch sprite file into memory
  :EXO_DECRUNCH(CRUNCHED_SPRITE_END)
    
  // [1] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE) = 1 -- _deref_pbuc1=vbuc2 
  // Show the loaded sprite on screen
  lda #1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE
  // [2] phi from main to main::toSpritePtr1 [phi:main->main::toSpritePtr1]
  // main::toSpritePtr1
  // main::@1
  // [3] *SPRITES_PTR = main::toSpritePtr1_return#0 -- _deref_pbuc1=vbuc2 
  lda #toSpritePtr1_return
  sta SPRITES_PTR
  // [4] *SPRITES_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta SPRITES_COLOR
  // [5] *SPRITES_XPOS = $15 -- _deref_pbuc1=vbuc2 
  lda #$15
  sta SPRITES_XPOS
  // [6] *SPRITES_YPOS = $33 -- _deref_pbuc1=vbuc2 
  lda #$33
  sta SPRITES_YPOS
  // main::@return
  // [7] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
// The exomizer decruncher
EXOMIZER:
.const EXO_LITERAL_SEQUENCES_USED = true
    .const EXO_ZP_BASE = $02
    .const EXO_DECRUNCH_TABLE = $0200
    #import "exomizer_decrunch.asm"

.segment Data
// Array with crunched data created using inline kickasm
CRUNCHED_SPRITE:
.modify MemExomizer(false, true) {
	    .pc = SPRITE
        .var pic = LoadPicture("sprite.png", List().add($000000, $ffffff))
        .for (var y=0; y<21; y++)
            .for (var x=0;x<3; x++)
                .byte pic.getSinglecolorByte(x,y)
    }
    CRUNCHED_SPRITE_END:


