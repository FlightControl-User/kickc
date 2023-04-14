// Test array index pointer rewriting
// 8bit array with 16bit index
// Fibonacci calculation uses adjacent indices inside the loop
  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
.segment Code
main: {
    .label i = 2
    .label main__4 = 8
    .label main__5 = 4
    .label main__6 = 6
    // fibs[0] = 0
    lda #0
    sta fibs
    // fibs[1] = 1
    lda #1
    sta fibs+1
    lda #<0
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
    // fibs[i]+fibs[i+1]
    lda.z i
    clc
    adc #<fibs
    sta.z main__4
    lda.z i+1
    adc #>fibs
    sta.z main__4+1
    lda.z i
    clc
    adc #<fibs+1
    sta.z main__5
    lda.z i+1
    adc #>fibs+1
    sta.z main__5+1
    ldy #0
    lda (main__4),y
    clc
    adc (main__5),y
    tax
    // fibs[i+2] = fibs[i]+fibs[i+1]
    lda.z i
    clc
    adc #<fibs+2
    sta.z main__6
    lda.z i+1
    adc #>fibs+2
    sta.z main__6+1
    txa
    sta (main__6),y
    // for(unsigned short i=0;i<NUM_FIBS-2;i++)
    inc.z i
    bne !+
    inc.z i+1
  !:
    jmp __b1
}
.segment Data
  fibs: .fill $19, 0
