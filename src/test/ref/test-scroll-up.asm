// Tests different ways of scrolling up the screen
  // Commodore 64 PRG executable file
.file [name="test-scroll-up.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  .label screen = $400
.segment Code
main: {
    // scrollup1()
    jsr scrollup1
    // scrollup2()
    jsr scrollup2
    // scrollup3()
    jsr scrollup3
    // }
    rts
}
scrollup1: {
    .label scrollup1__4 = 2
    .label line = 4
    .label scrollup1__5 = 8
    .label scrollup1__6 = 2
    lda #<0
    sta.z line
    sta.z line+1
  __b1:
    // for (word line = 0; line < 40*24; line += 40)
    lda.z line+1
    cmp #>$28*$18
    bcc __b4
    bne !+
    lda.z line
    cmp #<$28*$18
    bcc __b4
  !:
    // }
    rts
  __b4:
    ldx #0
  __b2:
    // for (byte c=0; c<40; ++c)
    cpx #$28
    bcc __b3
    // line += 40
    lda #$28
    clc
    adc.z line
    sta.z line
    bcc !+
    inc.z line+1
  !:
    jmp __b1
  __b3:
    // line+c
    txa
    clc
    adc.z line
    sta.z scrollup1__4
    lda #0
    adc.z line+1
    sta.z scrollup1__4+1
    // screen[line+c] = screen[line+c+40]
    lda.z scrollup1__4
    clc
    adc #<screen+$28
    sta.z scrollup1__5
    lda.z scrollup1__4+1
    adc #>screen+$28
    sta.z scrollup1__5+1
    lda.z scrollup1__6
    clc
    adc #<screen
    sta.z scrollup1__6
    lda.z scrollup1__6+1
    adc #>screen
    sta.z scrollup1__6+1
    ldy #0
    lda (scrollup1__5),y
    sta (scrollup1__6),y
    // for (byte c=0; c<40; ++c)
    inx
    jmp __b2
}
scrollup2: {
    .label line1 = 6
    .label line2 = 4
    .label l = $a
    lda #0
    sta.z l
    lda #<screen
    sta.z line1
    lda #>screen
    sta.z line1+1
    lda #<screen+$28
    sta.z line2
    lda #>screen+$28
    sta.z line2+1
  __b1:
    ldx #0
  __b2:
    // *line1++ = *line2++
    ldy #0
    lda (line2),y
    sta (line1),y
    // *line1++ = *line2++;
    inc.z line1
    bne !+
    inc.z line1+1
  !:
    inc.z line2
    bne !+
    inc.z line2+1
  !:
    // for (byte c: 0..39)
    inx
    cpx #$28
    bne __b2
    // for( byte l: 0..23 )
    inc.z l
    lda #$18
    cmp.z l
    bne __b1
    // }
    rts
}
scrollup3: {
    .label l2 = 2
    .label line = 6
    .label scrollup3__3 = 8
    .label scrollup3__4 = 4
    lda #<0
    sta.z line
    sta.z line+1
  __b1:
    // for (word line = 0; line < 40*24; line += 40)
    lda.z line+1
    cmp #>$28*$18
    bcc __b2
    bne !+
    lda.z line
    cmp #<$28*$18
    bcc __b2
  !:
    // }
    rts
  __b2:
    lda.z line
    sta.z l2
    lda.z line+1
    sta.z l2+1
    ldx #0
  __b3:
    // for (byte c=0; c<40; ++c)
    cpx #$28
    bcc __b4
    // line += 40
    lda #$28
    clc
    adc.z line
    sta.z line
    bcc !+
    inc.z line+1
  !:
    jmp __b1
  __b4:
    // screen[l2++] = screen[l2+40]
    lda.z l2
    clc
    adc #<screen+$28
    sta.z scrollup3__3
    lda.z l2+1
    adc #>screen+$28
    sta.z scrollup3__3+1
    lda.z l2
    clc
    adc #<screen
    sta.z scrollup3__4
    lda.z l2+1
    adc #>screen
    sta.z scrollup3__4+1
    ldy #0
    lda (scrollup3__3),y
    sta (scrollup3__4),y
    // screen[l2++] = screen[l2+40];
    inc.z l2
    bne !+
    inc.z l2+1
  !:
    // for (byte c=0; c<40; ++c)
    inx
    jmp __b3
}
