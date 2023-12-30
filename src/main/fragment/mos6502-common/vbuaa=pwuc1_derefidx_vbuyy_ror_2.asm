clc
lda {c1}+1,y
ror
sta $ff
lda {c1},y
ror
sta $fe
clc
ror $ff
lda $fe
ror
