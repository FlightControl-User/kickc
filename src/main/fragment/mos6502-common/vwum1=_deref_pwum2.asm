ldy {m2}
sty $fe
ldy {m2}+1
sty $ff
ldy #0
lda ($fe),y
sta {m1}
iny
lda ($fe),y
sta {m1}+1