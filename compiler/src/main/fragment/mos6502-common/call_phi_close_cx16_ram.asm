// @scratch 1
sta {s1}
lda $0
pha
lda #{c1}
sta $0
lda {s1}
jsr {la1}
sta {s1}
pla
sta $0
lda {s1}
