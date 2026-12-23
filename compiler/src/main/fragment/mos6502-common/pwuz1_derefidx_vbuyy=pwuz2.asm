lda {z1}
sta $fe
lda {z1}+1
sta $ff
lda {z2}
sta ($fe),y
iny
lda {z2}+1
sta ($fe),y
