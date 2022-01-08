lda #<{c2}
cmp {m1}+{c1}
iny
lda #>{c2}
sbc {m1}+{c1}+1
bvc !+
eor #$80
!:
bmi {la1}
!e:
