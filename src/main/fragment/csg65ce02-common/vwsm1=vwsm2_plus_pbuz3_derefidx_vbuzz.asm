clc
lda {m2}
adc ({z3}),z
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
