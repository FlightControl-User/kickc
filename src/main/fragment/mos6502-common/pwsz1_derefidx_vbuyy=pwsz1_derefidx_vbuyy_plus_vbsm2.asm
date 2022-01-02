lda ({z1}),y
clc
adc {m2}
sta ({z1}),y
iny
ldx {m2}
bmi !n+
lda ({z1}),y
adc #$00
jmp !e+
!n:
lda ({z1}),y
adc #$FF
!e:
sta ({z1}),y
