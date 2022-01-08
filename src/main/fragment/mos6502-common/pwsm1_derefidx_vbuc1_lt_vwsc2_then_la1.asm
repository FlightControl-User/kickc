lda {m1}+{c1}
cmp #<{c2}
lda {m1}+{c1}+1
sbc #>{c2}
bvc !+
eor #$80
!:
bmi {la1}