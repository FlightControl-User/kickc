// Test array index pointer rewriting
// 16bit array with 16bit index
// Fibonacci calculation uses adjacent indices inside the loop
  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .const SIZEOF_UNSIGNED_INT = 2
.segment Code
main: {
    .label main__1 = 4
    .label main__2 = 2
    .label main__3 = 2
    .label main__6 = 8
    .label main__7 = 2
    .label main__8 = 4
    .label i = 6
    .label main__9 = 8
    .label main__10 = 2
    .label main__11 = 4
    // fibs[0] = 0
    lda #<0
    sta fibs
    sta fibs+1
    // fibs[1] = 1
    lda #<1
    sta fibs+1*SIZEOF_UNSIGNED_INT
    lda #>1
    sta fibs+1*SIZEOF_UNSIGNED_INT+1
    sta.z i
    sta.z i+1
  __b1:
    // for(unsigned short i=0;i<NUM_FIBS-2;i++)
    lda.z i+1
    bne !+
    lda.z i
    cmp #$19-2
    bcc __b2
  !:
    // }
    rts
  __b2:
    // i+2
    lda #2
    clc
    adc.z i
    sta.z main__1
    lda #0
    adc.z i+1
    sta.z main__1+1
    // i+1
    clc
    lda.z i
    adc #1
    sta.z main__2
    lda.z i+1
    adc #0
    sta.z main__2+1
    // fibs[i]+fibs[i+1]
    lda.z i
    asl
    sta.z main__6
    lda.z i+1
    rol
    sta.z main__6+1
    asl.z main__7
    rol.z main__7+1
    lda.z main__9
    clc
    adc #<fibs
    sta.z main__9
    lda.z main__9+1
    adc #>fibs
    sta.z main__9+1
    lda.z main__10
    clc
    adc #<fibs
    sta.z main__10
    lda.z main__10+1
    adc #>fibs
    sta.z main__10+1
    ldy #0
    clc
    lda (main__3),y
    adc (main__9),y
    pha
    iny
    lda (main__3),y
    adc (main__9),y
    sta.z main__3+1
    pla
    sta.z main__3
    // fibs[i+2] = fibs[i]+fibs[i+1]
    asl.z main__8
    rol.z main__8+1
    lda.z main__11
    clc
    adc #<fibs
    sta.z main__11
    lda.z main__11+1
    adc #>fibs
    sta.z main__11+1
    ldy #0
    lda.z main__3
    sta (main__11),y
    iny
    lda.z main__3+1
    sta (main__11),y
    // for(unsigned short i=0;i<NUM_FIBS-2;i++)
    inc.z i
    bne !+
    inc.z i+1
  !:
    jmp __b1
}
.segment Data
  fibs: .fill 2*$19, 0
