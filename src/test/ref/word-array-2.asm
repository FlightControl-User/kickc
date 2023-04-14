// Tests a word-array with 128+ elements
  // Commodore 64 PRG executable file
.file [name="word-array-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .const SIZEOF_UNSIGNED_INT = 2
.segment Code
main: {
    .label SCREEN = $400
    .label main__0 = 4
    .label main__1 = 4
    .label main__3 = 2
    .label main__6 = 4
    .label main__7 = 2
    .label main__8 = 2
    ldx #0
  __b1:
    // ((word)i)*0x100
    txa
    sta.z main__6
    lda #0
    sta.z main__6+1
    lda.z main__0
    sta.z main__0+1
    lda #0
    sta.z main__0
    // ((word)i)*0x100+i
    txa
    clc
    adc.z main__1
    sta.z main__1
    bcc !+
    inc.z main__1+1
  !:
    // words[(word)i] = ((word)i)*0x100+i
    txa
    sta.z main__7
    lda #0
    sta.z main__7+1
    asl.z main__3
    rol.z main__3+1
    lda.z main__8
    clc
    adc #<words
    sta.z main__8
    lda.z main__8+1
    adc #>words
    sta.z main__8+1
    ldy #0
    lda.z main__1
    sta (main__8),y
    iny
    lda.z main__1+1
    sta (main__8),y
    // for(byte i: 0..0xff)
    inx
    cpx #0
    bne __b1
    // SCREEN[0] = words[(word)255]
    lda words+$ff*SIZEOF_UNSIGNED_INT
    sta SCREEN
    lda words+$ff*SIZEOF_UNSIGNED_INT+1
    sta SCREEN+1
    // }
    rts
}
.segment Data
  words: .fill 2*$100, 0
