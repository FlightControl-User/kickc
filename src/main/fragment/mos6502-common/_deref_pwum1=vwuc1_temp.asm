ldy {m1}
sty $fe
ldy {m1}+1
sty $ff
ldy #0
lda #<{c1}
sta ($fe),y
iny
lda #>{c1}
sta ($fe),y
