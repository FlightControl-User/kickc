lda {m1}
sta $fe
lda {m1}+1
sta $ff
sty {m1}+1
ldy {m2}
lda ($fe),y
sta {m1}