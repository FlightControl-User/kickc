// Minimal struct -  array with 256+ structs
  // Commodore 64 PRG executable file
.file [name="struct-ptr-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .const SIZEOF_STRUCT_POINT = 2
  .const OFFSET_STRUCT_POINT_Y = 1
.segment Code
main: {
    .label SCREEN = $400
    .label main__2 = 2
    .label main__3 = 4
    .label main__5 = 2
    .label i = 6
    .label i1 = 8
    .label main__6 = $a
    .label main__7 = 4
    lda #<0
    sta.z i
    sta.z i+1
  __b1:
    // points[i] = { 2, (byte)i }
    lda.z i
    asl
    sta.z main__2
    lda.z i+1
    rol
    sta.z main__2+1
    lda.z main__5
    clc
    adc #<points
    sta.z main__5
    lda.z main__5+1
    adc #>points
    sta.z main__5+1
    lda #2
    ldy #0
    sta (main__5),y
    ldy #OFFSET_STRUCT_POINT_Y
    lda.z i
    sta (main__5),y
    // for( word i: 0..499)
    inc.z i
    bne !+
    inc.z i+1
  !:
    lda.z i+1
    cmp #>$1f4
    bne __b1
    lda.z i
    cmp #<$1f4
    bne __b1
    lda #<0
    sta.z i1
    sta.z i1+1
  __b2:
    // SCREEN[i] = points[i]
    lda.z i1
    asl
    sta.z main__3
    lda.z i1+1
    rol
    sta.z main__3+1
    lda.z main__3
    clc
    adc #<points
    sta.z main__6
    lda.z main__3+1
    adc #>points
    sta.z main__6+1
    lda.z main__7
    clc
    adc #<SCREEN
    sta.z main__7
    lda.z main__7+1
    adc #>SCREEN
    sta.z main__7+1
    ldy #0
  !:
    lda (main__6),y
    sta (main__7),y
    iny
    cpy #SIZEOF_STRUCT_POINT
    bne !-
    // for( word i: 0..499)
    inc.z i1
    bne !+
    inc.z i1+1
  !:
    lda.z i1+1
    cmp #>$1f4
    bne __b2
    lda.z i1
    cmp #<$1f4
    bne __b2
    // }
    rts
}
.segment Data
  points: .fill 2*$1f4, 0
