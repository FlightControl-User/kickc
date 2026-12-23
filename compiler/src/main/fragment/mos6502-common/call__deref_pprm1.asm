// Stage both bytes because an NMOS JMP ($xxff) reads the high byte from $xx00.
pha
lda {m1}
sta $fe
lda {m1}+1
sta $ff
pla
jsr {la1}
{la1}: @outside_flow
jmp ($fe) @outside_flow