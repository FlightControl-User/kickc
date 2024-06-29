  // Commodore 64 PRG executable file
.file [name="struct-ptr-35.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_TILE_COUNT = 4

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label i = 2
  .label main__1 = 4
  .label main__4 = 4
  .label main__5 = 6
  .label tile = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwsz1=vwsc1 
  lda #<0
  sta.z i
  sta.z i+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$1 = main::i#2 << 1 -- vwsz1=vwsz2_rol_1 
  lda.z i
  asl
  sta.z main__1
  lda.z i+1
  rol
  sta.z main__1+1
  // [3] main::$4 = TileDB + main::$1 -- qssz1=qssc1_plus_vwsz1 
  clc
  lda #<TileDB
  adc.z main__4
  sta.z main__4
  lda #>TileDB
  adc.z main__4+1
  sta.z main__4+1
  // [4] main::tile#0 = *main::$4 -- pssz1=_deref_qssz1 
  ldy #0
  lda (tile),y
  pha
  iny
  lda (tile),y
  sta.z tile+1
  pla
  sta.z tile
  // [5] main::$5 = main::SCREEN + main::i#2 -- pbuz1=pbuc1_plus_vwsz2 
  lda #<SCREEN
  clc
  adc.z i
  sta.z main__5
  lda #>SCREEN
  adc.z i+1
  sta.z main__5+1
  // [6] *main::$5 = ((char *)main::tile#0)[OFFSET_STRUCT_TILE_COUNT] -- _deref_pbuz1=pbuz2_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_TILE_COUNT
  lda (tile),y
  ldy #0
  sta (main__5),y
  // [7] main::i#1 = ++ main::i#2 -- vwsz1=_inc_vwsz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [8] if(main::i#1!=2) goto main::@1 -- vwsz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>2
  bne __b1
  lda.z i
  cmp #<2
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  PlayerSprites: .fill 4*$c, 0
.segment Data
  Enemy2Sprites: .fill 4*$c, 0
.segment Data
  TileDB: .word S1, S2
.segment Data
  S1: .word PlayerSprites, $14
  .byte $40
  .text "Sven"
  .byte 0
  .fill $f, 0
.segment Data
  S2: .word Enemy2Sprites, $32
  .byte $80
  .text "Jesper"
  .byte 0
  .fill $d, 0

