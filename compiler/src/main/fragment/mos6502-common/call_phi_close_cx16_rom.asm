// @scratch 1
sta {s1}
lda $1
pha
lda #{c1}
sta $1
lda {s1}
jsr {la1}
sta {s1}
pla
sta $1
lda {s1}
