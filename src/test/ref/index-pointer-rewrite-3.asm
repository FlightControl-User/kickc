// Test array index pointer rewriting
// 16bit array with 16bit index
  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
.segment Code
main: {
    .label main__1 = 2
    .label i = 4
    .label main__2 = 2
    lda #<0
    sta.z i
    sta.z i+1
  __b1:
    // for(unsigned short i=0;i<NUM_ENTITIES;i++)
    lda.z i+1
    bne !+
    lda.z i
    cmp #$19
    bcc __b2
  !:
    // }
    rts
  __b2:
    // entities[i] = 7
    lda.z i
    asl
    sta.z main__1
    lda.z i+1
    rol
    sta.z main__1+1
    lda.z main__2
    clc
    adc #<entities
    sta.z main__2
    lda.z main__2+1
    adc #>entities
    sta.z main__2+1
    lda #7
    ldy #0
    sta (main__2),y
    tya
    iny
    sta (main__2),y
    // for(unsigned short i=0;i<NUM_ENTITIES;i++)
    inc.z i
    bne !+
    inc.z i+1
  !:
    jmp __b1
}
.segment Data
  entities: .fill 2*$19, 0
