lda {z1}
cmp #<{c1}
bcc {la1}
lda #>{c1}
cmp {z1}+1
bcc {la1}