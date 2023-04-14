  // Commodore 64 PRG executable file
.file [name="struct-ptr-35.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .const OFFSET_STRUCT_TILE_COUNT = 4
.segment Code
main: {
    .label SCREEN = $400
    .label main__1 = 2
    .label tile = 2
    .label i = 4
    .label main__4 = 2
    .label main__5 = 6
    lda #<0
    sta.z i
    sta.z i+1
  __b1:
    // struct Tile *tile = TileDB[i]
    lda.z i
    asl
    sta.z main__1
    lda.z i+1
    rol
    sta.z main__1+1
    clc
    lda #<TileDB
    adc.z main__4
    sta.z main__4
    lda #>TileDB
    adc.z main__4+1
    sta.z main__4+1
    ldy #0
    lda (tile),y
    pha
    iny
    lda (tile),y
    sta.z tile+1
    pla
    sta.z tile
    // SCREEN[i] =  tile->Count
    lda #<SCREEN
    clc
    adc.z i
    sta.z main__5
    lda #>SCREEN
    adc.z i+1
    sta.z main__5+1
    ldy #OFFSET_STRUCT_TILE_COUNT
    lda (tile),y
    ldy #0
    sta (main__5),y
    // for(int i:0..1)
    inc.z i
    bne !+
    inc.z i+1
  !:
    lda.z i+1
    cmp #>2
    bne __b1
    lda.z i
    cmp #<2
    bne __b1
    // }
    rts
}
.segment Data
  PlayerSprites: .fill 4*$c, 0
  Enemy2Sprites: .fill 4*$c, 0
  TileDB: .word S1, S2
  S1: .word PlayerSprites, $14
  .byte $40
  .text "Sven"
  .byte 0
  .fill $f, 0
  S2: .word Enemy2Sprites, $32
  .byte $80
  .text "Jesper"
  .byte 0
  .fill $d, 0
