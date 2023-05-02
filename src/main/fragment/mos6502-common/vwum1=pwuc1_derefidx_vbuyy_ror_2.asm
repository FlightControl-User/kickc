clc
lda {c1},y
ror
sta {m1}
lda {c1}+1,y
ror
sta {m1}+1
clc
ror {m1}
ror {m1}+1
