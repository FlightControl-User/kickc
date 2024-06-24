  // Commodore 64 PRG executable file
.file [name="inline-kasm-resource-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of inline kickasm resource data - using #pramga resource()
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label SPRITES_ENABLE = $d015
  .label SPRITES_XPOS = $d000
  .label SPRITES_YPOS = $d001

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *(SCREEN+$3f8) = (char)(unsigned int)SPRITE/$40 -- _deref_pbuc1=vbuc2 
  lda #$ff&SPRITE/$40
  sta SCREEN+$3f8
  // [1] *SPRITES_ENABLE = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta SPRITES_ENABLE
  // [2] *SPRITES_XPOS = $64 -- _deref_pbuc1=vbuc2 
  lda #$64
  sta SPRITES_XPOS
  // [3] *SPRITES_YPOS = $64 -- _deref_pbuc1=vbuc2 
  sta SPRITES_YPOS
  // main::@return
  // [4] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
.pc = $c00 "SPRITE"
SPRITE:
.var pic = LoadPicture("balloon.png", List().add($000000, $ffffff))
    .for (var y=0; y<21; y++)
        .for (var x=0;x<3; x++)
            .byte pic.getSinglecolorByte(x,y)


