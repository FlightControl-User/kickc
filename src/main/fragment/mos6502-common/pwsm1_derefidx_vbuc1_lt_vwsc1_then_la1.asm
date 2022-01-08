lda {m1}+{c1}
cmp #<{c1}
lda {m1}+{c1}+1
sbc #>{c1}
bvc !+
eor #$80
!:
bmi {la1}