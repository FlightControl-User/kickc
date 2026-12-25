// @scratch 2
// Stage both bytes because an NMOS JMP ($xxff) reads the high byte from $xx00.
pha
lda {m1}
sta {s1}
lda {m1}+1
sta {s1}+1
pla
jsr {la1}
{la1}: @outside_flow
jmp ({s1}) @outside_flow
