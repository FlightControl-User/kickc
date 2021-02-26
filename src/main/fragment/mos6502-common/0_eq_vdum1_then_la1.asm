lda #0
ora {m1}
bne !+
ora {m1}+1
bne !+
ora {m1}+2
bne !+
ora {m1}+3
bne !+
beq {la1}
!: