clc
lda {c1},x
ror
sta {m1}
lda {c1}+1,x
ror
sta {m1}+1
clc
ror {m1}
ror {m1}+1
