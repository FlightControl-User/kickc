// Test array index pointer rewriting
// struct array with 16bit index
  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .const OFFSET_STRUCT_BALL_VEL = 1
  .const OFFSET_STRUCT_BALL_SYM = 2
.segment Code
main: {
    .label main__2 = 2
    .label main__8 = 2
    .label i = 4
    .label main__10 = 2
    lda #<0
    sta.z i
    sta.z i+1
  __b1:
    // for(unsigned short i=0;i<NUM_BALLS;i++)
    lda.z i+1
    bne !+
    lda.z i
    cmp #$19
    bcc __b2
  !:
    // }
    rts
  __b2:
    // balls[i].pos += balls[i].vel
    lda.z i
    asl
    sta.z main__10
    lda.z i+1
    rol
    sta.z main__10+1
    clc
    lda.z main__2
    adc.z i
    sta.z main__2
    lda.z main__2+1
    adc.z i+1
    sta.z main__2+1
    lda.z main__8
    clc
    adc #<balls
    sta.z main__8
    lda.z main__8+1
    adc #>balls
    sta.z main__8+1
    ldy #0
    lda (main__8),y
    ldy #OFFSET_STRUCT_BALL_VEL
    clc
    adc (main__8),y
    ldy #0
    sta (main__8),y
    // balls[i].vel += 10
    lda #$a
    ldy #OFFSET_STRUCT_BALL_VEL
    clc
    adc (main__8),y
    sta (main__8),y
    // balls[i].sym ='*'
    lda #'*'
    ldy #OFFSET_STRUCT_BALL_SYM
    sta (main__8),y
    // for(unsigned short i=0;i<NUM_BALLS;i++)
    inc.z i
    bne !+
    inc.z i+1
  !:
    jmp __b1
}
.segment Data
  balls: .fill 3*$19, 0
