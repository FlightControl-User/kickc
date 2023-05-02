clc
lda {c1}+1,x
ror
sta $ff
lda {c1},x
ror
sta $fe
clc
ror $ff
lda $fe
ror
