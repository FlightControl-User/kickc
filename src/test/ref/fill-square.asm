// Fill a square on the screen
  // Commodore 64 PRG executable file
.file [name="fill-square.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .label SCREEN = $400
.segment Code
main: {
    .label main__0 = 2
    .label main__5 = 2
    .label line = 2
    .label y = 4
    .label main__6 = 5
    .label main__7 = 2
    lda #5
    sta.z y
  __b1:
    // (word)y*40
    lda.z y
    sta.z main__5
    lda #0
    sta.z main__5+1
    lda.z main__5
    asl
    sta.z main__6
    lda.z main__5+1
    rol
    sta.z main__6+1
    asl.z main__6
    rol.z main__6+1
    clc
    lda.z main__7
    adc.z main__6
    sta.z main__7
    lda.z main__7+1
    adc.z main__6+1
    sta.z main__7+1
    asl.z main__0
    rol.z main__0+1
    asl.z main__0
    rol.z main__0+1
    asl.z main__0
    rol.z main__0+1
    // byte* line = SCREEN+(word)y*40
    lda.z line
    clc
    adc #<SCREEN
    sta.z line
    lda.z line+1
    adc #>SCREEN
    sta.z line+1
    ldy #5
  __b2:
    // x+y
    tya
    clc
    adc.z y
    // line[x] = x+y
    sta (line),y
    // for( byte x: 5..15)
    iny
    cpy #$10
    bne __b2
    // for( byte y: 5..15)
    inc.z y
    lda #$10
    cmp.z y
    bne __b1
    // }
    rts
}
