lda {m1}
sta $fe
lda {m1}+1
sta $ff
ldy {c2}
lda ($fe),y
sta {c1},x
iny
lda ($fe),y
sta {c1}+1,x