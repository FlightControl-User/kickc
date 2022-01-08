//KICKC FRAGMENT CACHE 16340d9cde 16340dbeb7
//FRAGMENT vwsz1=vwsc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT isr_rom_sys_cx16_entry

//FRAGMENT vbum1=_deref_pbuc1
lda {c1}
sta {m1}
//FRAGMENT vbum1=vbum2
lda {m2}
sta {m1}
//FRAGMENT _deref_pwsc1=_deref_pwsc2
lda {c2}
sta {c1}
lda {c2}+1
sta {c1}+1
//FRAGMENT _deref_pwsc1=vwsz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
//FRAGMENT _deref_pbuc1=vbum1
lda {m1}
sta {c1}
//FRAGMENT vbum1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {m1}
//FRAGMENT 0_neq_vbum1_then_la1
lda {m1}
bne {la1}
//FRAGMENT _deref_pbuc1=_inc__deref_pbuc1
inc {c1}
//FRAGMENT pprz1=_deref_qprc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT _deref_pbuc1=vbuc2
lda #{c2}
sta {c1}
//FRAGMENT isr_rom_sys_cx16_exit
jmp $e034
//FRAGMENT vbum1=vbuc1
lda #{c1}
sta {m1}
//FRAGMENT vbum1_lt__deref_pbuc1_then_la1
lda {m1}
cmp {c1}
bcc {la1}
//FRAGMENT vbum1=_deref_pbuc1_minus_1
ldx {c1}
dex
stx {m1}
//FRAGMENT vwum1=vwum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT pbuz1=pbuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT pbuz1=pbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT 0_neq_vwum1_then_la1
lda {m1}
ora {m1}+1
bne {la1}
//FRAGMENT pbuz1=pbuz2_plus_vwum3
lda {m3}
clc
adc {z2}
sta {z1}
lda {m3}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vwum1=vwum2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
//FRAGMENT _deref_pbuc1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {c1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {c1}
//FRAGMENT vbum1_lt_vbuc1_then_la1
lda {m1}
cmp #{c1}
bcc {la1}
//FRAGMENT _deref_qprc1=pprc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT 0_eq_vbum1_then_la1
lda {m1}
beq {la1}
//FRAGMENT pssz1=_deref_qssc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT vbum1=_inc_vbum1
inc {m1}
//FRAGMENT vbum1=vbum2_rol_1
lda {m2}
asl
sta {m1}
//FRAGMENT pssz1=qssc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT 0_eq__deref_pbuc1_then_la1
lda {c1}
cmp #0
beq {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_minus_vbuc2
lda {c1}
sec
sbc #{c2}
sta {c1}
//FRAGMENT 0_neq__deref_pwuc1_then_la1
lda {c1}
ora {c1}+1
bne {la1}
//FRAGMENT vwum1=_deref_pwuc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT pwsz1_derefidx_vbuc1_gt_vbsc2_then_la1
NO_SYNTHESIS
//FRAGMENT pwsz1_derefidx_vbuc1_gt_vwsc2_then_la1
ldy #{c1}
lda #<{c2}
cmp ({z1}),y
iny
lda #>{c2}
sbc ({z1}),y
bvc !+
eor #$80
!:
bmi {la1}
!e:
//FRAGMENT pwsz1_derefidx_vbuc1_lt_vwsc2_then_la1
ldy #{c1}
lda ({z1}),y
cmp #<{c2}
iny
lda ({z1}),y
sbc #>{c2}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT 0_eq_vwum1_then_la1
lda {m1}
ora {m1}+1
beq {la1}
//FRAGMENT vwum1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1_neq__deref_pwuc1_then_la1
ldy #1
lda {m1}+1
cmp {c1}+1
bne {la1}
dey
lda {m1}
cmp {c1}
bne {la1}
//FRAGMENT pssz1=qssz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vwsm1=pwsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT pbsz1_derefidx_vbuc1=vbsc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbsz1_derefidx_vbuc1=pbsz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1_le_0_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
beq {la1}
//FRAGMENT pbuz1_derefidx_vbuc1=_dec_pbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
sec
sbc #1
sta ({z1}),y
//FRAGMENT 0_neq_pbuz1_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
bne {la1}
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
ldy #{c1}
sta ({z1}),y
//FRAGMENT _deref_pwsc1_ge__deref_pwsc2_then_la1
lda {c1}
cmp {c2}
lda {c1}+1
sbc {c2}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_minus_1
ldy #{c1}
lda ({z1}),y
sec
sbc #1
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT _deref_pwsc1_le__deref_pwsc2_then_la1
lda {c2}
cmp {c1}
lda {c2}+1
sbc {c1}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT pbuz1_derefidx_vbuc1_ge_vbuc2_then_la1
ldy #{c1}
lda ({z1}),y

cmp #{c2}
bcs {la1}
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_plus_1
ldy #{c1}
lda ({z1}),y
inc
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1_neq_vbuc2_then_la1
ldy #{c1}
lda ({z1}),y

cmp #{c2}
bne {la1}
//FRAGMENT pbuz1_derefidx_vbuc1_lt_vbuc2_then_la1
ldy #{c1}
lda ({z1}),y

cmp #{c2}
bcc {la1}
//FRAGMENT pwsz1_derefidx_vbuc1=_deref_pwsc2
ldy #{c1}
lda {c2}
sta ({z1}),y
iny
lda {c2}+1
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=_inc_pbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
inc
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_band_vbuc1
ldx #{c1}
ldy #{c1}
lda ({z1}),y
stx $ff
and $ff
sta ({z1}),y
//FRAGMENT vwsm1=vwsm2_plus_vbsc1
clc
lda {m2}
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT pwsz1_derefidx_vbuc1=vwsm2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT _deref_pbuc1_neq_vbuc2_then_la1
lda #{c2}
cmp {c1}
bne {la1}
//FRAGMENT vbsm1=pbsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1_eq_0_then_la1
lda {m1}
beq {la1}
//FRAGMENT vbum1_eq_vbuc1_then_la1
lda #{c1}
cmp {m1}
beq {la1}
//FRAGMENT vbsm1=vbsm2_plus_vbsm3
lda {m2}
clc
adc {m3}
sta {m1}
//FRAGMENT vbsm1_lt_vbsc1_then_la1
lda {m1}
sec
sbc #{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbsm1=vbsm2_ror_4
lda {m2}
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
sta {m1}
//FRAGMENT vwsm1=vwsm1_plus_vbsm2
lda {m2}
pha
clc
adc {m1}
sta {m1}
pla
ora #$7f
bmi !+
lda #0
!:
adc {m1}+1
sta {m1}+1
//FRAGMENT vbsm1=vbsm1_band_vbsc1
lda #{c1}
and {m1}
sta {m1}
//FRAGMENT vbsm1_gt_vbsc1_then_la1
lda {m1}
sec
sbc #{c1}
beq !e+
bvc !+
eor #$80
!:
bpl {la1}
!e:
//FRAGMENT vbsm1=_neg_vbsm2
lda {m2}
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT vwsm1=vwsm1_minus_vbsm2
lda {m2}
sta $fe
ora #$7f
bmi !+
lda #0
!:
sta $ff
sec
lda {m1}
sbc $fe
sta {m1}
lda {m1}+1
sbc $ff
sta {m1}+1
//FRAGMENT vbsm1=vbsm2_band_vbsc1
lda #{c1}
and {m2}
sta {m1}
//FRAGMENT pwuz1_derefidx_vbuc1=vwum2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbum2
lda {m2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbsz1_derefidx_vbuc1=vbsm2
lda {m2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_plus_vbuc2
lda #{c2}
ldy #{c1}
clc
adc ({z1}),y
sta ({z1}),y
//FRAGMENT vwum1=_dec_vwum1
lda {m1}
bne !+
dec {m1}+1
!:
dec {m1}
//FRAGMENT vbum1_neq_vbuc1_then_la1
lda #{c1}
cmp {m1}
bne {la1}
//FRAGMENT vbsm1=vbsm2
lda {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbum3
lda {m2}
clc
adc {m3}
sta {m1}
//FRAGMENT vbum1=vbum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
//FRAGMENT pssz1=pssz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vbsm1=vbsc1
lda #{c1}
sta {m1}
//FRAGMENT vwum1=vbuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwsm1=vwsm2_plus_pbsz3_derefidx_vbuc1
ldy #{c1}
clc
lda {m2}
adc ({z3}),y
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vwum1_eq_vwum2_then_la1
lda {m1}
cmp {m2}
bne !+
lda {m1}+1
cmp {m2}+1
beq {la1}
!:
//FRAGMENT _deref_pwuz1=vbuc1
lda #{c1}
ldy #0
sta ({z1}),y
tya
iny
sta ({z1}),y
//FRAGMENT _deref_pwuc1=vbuc2
lda #0
sta {c1}+1
lda #<{c2}
sta {c1}
//FRAGMENT vdum1=vduc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
lda #<{c1}>>$10
sta {m1}+2
lda #>{c1}>>$10
sta {m1}+3
//FRAGMENT vbum1=_deref_pbuc1_ror_7
lda {c1}
rol
rol
and #$01
sta {m1}
//FRAGMENT vbum1=vbuc1_rol_vbum2
lda #{c1}
ldy {m2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT _deref_pwuc1=vwum1
lda {m1}
sta {c1}
lda {m1}+1
sta {c1}+1
//FRAGMENT pbuz1=_deref_qbuc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT vbum1=_deref_pbuz2_band_vbuc1
lda #{c1}
ldy #0
and ({z2}),y
sta {m1}
//FRAGMENT vbum1=vbum2_ror_4
lda {m2}
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vwum1=pwuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vbum1=vbum2_ror_6
lda {m2}
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1=vbuc2
lda #{c2}
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbum2
lda {m2}
ldy {m1}
sta {c1},y
//FRAGMENT pbuz1=qbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT _deref_pbuz1=vbum2
lda {m2}
ldy #0
sta ({z1}),y
//FRAGMENT vbum1_le__deref_pbuc1_then_la1
lda {c1}
cmp {m1}
bcs {la1}
//FRAGMENT 0_lt__deref_pbuc1_then_la1
lda {c1}
cmp #0
bne {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuc3
lda #{c3}
ldy {c2}
sta {c1},y
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbum1
lda {m1}
ldy {c2}
sta {c1},y
//FRAGMENT vwum1=_word_vbum2
lda {m2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol__deref_pbuc1
ldy {c1}
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vbum1=_deref_pbuc1_rol_1
lda {c1}
asl
sta {m1}
//FRAGMENT pwuc1_derefidx_vbum1=vwum2
ldy {m1}
lda {m2}
sta {c1},y
lda {m2}+1
sta {c1}+1,y
//FRAGMENT pbum1=pbuz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT pbuz1=pbum2
lda {m2}
sta {z1}
lda {m2}+1
sta {z1}+1
//FRAGMENT vdum1=vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda {m2}+2
sta {m1}+2
lda {m2}+3
sta {m1}+3
//FRAGMENT vbum1=vbum2_rol_4
lda {m2}
asl
asl
asl
asl
sta {m1}
//FRAGMENT pssz1=pssc1_plus_vbum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
//FRAGMENT _deref_pwuz1=vwuc1
ldy #0
lda #<{c1}
sta ({z1}),y
iny
lda #>{c1}
sta ({z1}),y
//FRAGMENT vwum1=vwum2_minus_vwum3
lda {m2}
sec
sbc {m3}
sta {m1}
lda {m2}+1
sbc {m3}+1
sta {m1}+1
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
ldy #{c1}
sta ({z1}),y
ldy #{c2}+1
lda ({z1}),y
ldy #{c1}+1
sta ({z1}),y
//FRAGMENT vwum1=vwum2_minus_1
lda {m2}
sec
sbc #1
sta {m1}
lda {m2}+1
sbc #0
sta {m1}+1
//FRAGMENT vwum1=vwum2_ror_3
lda {m2}+1
lsr
sta {m1}+1
lda {m2}
ror
sta {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum2_plus_1
clc
lda {m2}
adc #1
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz1_derefidx_vbuc1_minus_vwum2

sec
ldy #{c1}
lda ({z1}),y
sbc {m2}
sta ({z1}),y
ldy #{c1}+1
lda ({z1}),y
sbc {m2}+1
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz1_derefidx_vbuc1_plus_vwum2

clc
ldy #{c1}
lda ({z1}),y
adc {m2}
sta ({z1}),y
ldy #{c1}+1
lda ({z1}),y
adc {m2}+1
sta ({z1}),y
//FRAGMENT vbum1=_byte1_vwum2
lda {m2}+1
sta {m1}
//FRAGMENT vbum1=vbum2_ror_2
lda {m2}
lsr
lsr
sta {m1}
//FRAGMENT vwum1=vwum2_rol_3
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {m1}
lda {m2}+1
and #>{c1}
sta {m1}+1
//FRAGMENT pbuz1=pbuz2_plus_vwuc1
clc
lda {z2}
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwum1_eq_vwuc1_then_la1
lda {m1}
cmp #<{c1}
bne !+
lda {m1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT vwuz1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {z1}
lda {m2}+1
and #>{c1}
sta {z1}+1
//FRAGMENT vbum1=vbum2_ror_5
lda {m2}
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT pbuz1_neq_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT pbuz1=_inc_pbuz1
inc {z1}
bne !+
inc {z1}+1
!:
//FRAGMENT vwum1=_inc_vwum1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vbum1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1=_byte0_vwum2
lda {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_vbuc1
lda #{c1}
ora {m2}
sta {m1}
//FRAGMENT vwum1_lt_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bcc {la1}
bne !+
lda {m1}
cmp {m2}
bcc {la1}
!:
//FRAGMENT _deref_pbuc1=_deref_pbuz1
ldy #0
lda ({z1}),y
sta {c1}
//FRAGMENT pvoz1=pvoc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwum1=vwum2_plus_vwuc1
clc
lda {m2}
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_vbum3
lda {m2}
ora {m3}
sta {m1}
//FRAGMENT vbum1_lt_vbum2_then_la1
lda {m1}
cmp {m2}
bcc {la1}
//FRAGMENT vwum1=vwuz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT pwuz1=pwuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT pwuz1_derefidx_vbum2=vwum3
ldy {m2}
lda {m3}
sta ({z1}),y
iny
lda {m3}+1
sta ({z1}),y
//FRAGMENT pbuz1=pbuz2_minus_vwuc1
lda {z2}
sec
sbc #<{c1}
sta {z1}
lda {z2}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT vwum1=vwuz2_plus_vwum3
lda {z2}
clc
adc {m3}
sta {m1}
lda {z2}+1
adc {m3}+1
sta {m1}+1
//FRAGMENT vbum1_ge_vbum2_then_la1
lda {m1}
cmp {m2}
bcs {la1}
//FRAGMENT vbum1=vbum1_minus_vbum2
lda {m1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vwum1=pwuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=vwuc1_plus_vwum2
clc
lda {m2}
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum2_ror_5
lda {m2}+1
lsr
sta {m1}+1
lda {m2}
ror
sta {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vbum1=_lo_vwum2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_hi_vwum2
lda {m2}+1
sta {m1}
//FRAGMENT vbum1=vbum2_rol_3
lda {m2}
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=_lo_vwsm2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_hi_vwsm2
lda {m2}+1
sta {m1}
//FRAGMENT pvoz1=pvoz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT _deref_pwuz1=vwum2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT qssz1_derefidx_vbuc1=pssc2
ldy #{c1}
lda #<{c2}
sta ({z1}),y
iny
lda #>{c2}
sta ({z1}),y
//FRAGMENT vwsm1=_deref_pwsc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT 0_eq_pbuz1_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
beq {la1}
//FRAGMENT vwsm1=vwsm1_plus_vbsc1
clc
lda {m1}
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_bxor_vbuc2
lda #{c2}
ldy #{c1}
eor ({z2}),y
sta {m1}
//FRAGMENT _deref_pbuc1_lt_vbuc2_then_la1
lda {c1}
cmp #{c2}
bcc {la1}
//FRAGMENT vbum1=vbuc1_plus__deref_pbuc2
lda #{c1}
clc
adc {c2}
sta {m1}
//FRAGMENT vwsm1_lt_0_then_la1
lda {m1}+1
bmi {la1}
//FRAGMENT vwsm1=_neg_vwsm1
sec
lda #0
sbc {m1}
sta {m1}
lda #0
sbc {m1}+1
sta {m1}+1
//FRAGMENT vbsm1_lt_0_then_la1
lda {m1}
bmi {la1}
//FRAGMENT vbsm1=_neg_vbsm1
lda {m1}
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
//FRAGMENT vbum1=vbuc1_minus_vbum2
lda #{c1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_ror_vbum3
lda {m2}
ldy {m3}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT pbsc1_derefidx_vbum1_eq_vbsc2_then_la1
ldy {m1}
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT vbum1=_neg_vbum1
lda {m1}
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT vbum1_ge_vbuc1_then_la1
lda {m1}
cmp #{c1}
bcs {la1}
//FRAGMENT vwum1=vwuc1_minus_vbum2
sec
lda #<{c1}
sbc {m2}
sta {m1}
lda #>{c1}
sbc #0
sta {m1}+1
//FRAGMENT vwum1=_word_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_plus_vbsm3
ldy #{c1}
lda ({z2}),y
clc
adc {m3}
sta {m1}
//FRAGMENT vwum1=vwum2_minus_vbuc1
sec
lda {m2}
sbc #{c1}
sta {m1}
lda {m2}+1
sbc #0
sta {m1}+1
//FRAGMENT _deref_pwuc1=_deref_pwuc1_plus_vwum1
clc
lda {c1}
adc {m1}
sta {c1}
lda {c1}+1
adc {m1}+1
sta {c1}+1
//FRAGMENT pssz1=pssc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwum1_eq_vbuc1_then_la1
lda #{c1}
cmp {m1}
bne !+
lda {m1}+1
bne !+
jmp {la1}
!:
//FRAGMENT vwum1_neq_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bne {la1}
lda {m1}
cmp #<{c1}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbum1=vwuc2
ldy {m1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT vbum1=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
sta {m1}
//FRAGMENT vwum1=_lo_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vwum1=_hi_vdum2
lda {m2}+2
sta {m1}
lda {m2}+3
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbum1=_byte_vwum2
ldy {m1}
lda {m2}
sta {c1},y
//FRAGMENT vbum1=vbum2_rol_2
lda {m2}
asl
asl
sta {m1}
//FRAGMENT pduc1_derefidx_vbum1=vdum2
ldy {m1}
lda {m2}
sta {c1},y
lda {m2}+1
sta {c1}+1,y
lda {m2}+2
sta {c1}+2,y
lda {m2}+3
sta {c1}+3,y
//FRAGMENT vdum1=vdum2_ror_1
lda {m2}+3
lsr
sta {m1}+3
lda {m2}+2
ror
sta {m1}+2
lda {m2}+1
ror
sta {m1}+1
lda {m2}
ror
sta {m1}
//FRAGMENT pwuc1_derefidx_vbum1=vbuc2
lda #{c2}
ldy {m1}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT _deref_pbuz1=_deref_pbuz1_band_vbuc1
lda #{c1}
ldy #0
and ({z1}),y
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=_deref_pbuz1
ldy #0
lda ({z1}),y
ldy #0
sta ({z1}),y
//FRAGMENT vwum1_lt_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {m1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT _deref_pbuc1=_deref_pbuc2
lda {c2}
sta {c1}
//FRAGMENT vdum1=vwuz2_plus_vdum3
lda {m3}
clc
adc {z2}
sta {m1}
lda {m3}+1
adc {z2}+1
sta {m1}+1
lda {m3}+2
adc #0
sta {m1}+2
lda {m3}+3
adc #0
sta {m1}+3
//FRAGMENT vbum1_lt_vwum2_then_la1
lda {m2}+1
bne {la1}
lda {m1}
cmp {m2}
bcc {la1}
//FRAGMENT vwum1=vwum1_plus__deref_pwuc1
clc
lda {c1}
adc {m1}
sta {m1}
lda {c1}+1
adc {m1}+1
sta {m1}+1
//FRAGMENT pwuz1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
lda #0
iny
sta ({z1}),y
//FRAGMENT vwum1=vwum2_bor_vwum3
lda {m2}
ora {m3}
sta {m1}
lda {m2}+1
ora {m3}+1
sta {m1}+1
//FRAGMENT vbum1=_byte_vwum2
lda {m2}
sta {m1}
//FRAGMENT vwum1=vwum2_plus_pwuc1_derefidx_vbum3
ldy {m3}
clc
lda {m2}
adc {c1},y
sta {m1}
lda {m2}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT vbum1=pbuc1_derefidx_(_deref_pbuc2)_rol_1
ldy {c2}
lda {c1},y
asl
sta {m1}
//FRAGMENT vwum1=vwum2_plus_vbum3
lda {m3}
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=_inc_pbuc1_derefidx_(_deref_pbuc2)
ldx {c2}
ldy {c2}
lda {c1},x
inc
sta {c1},y
//FRAGMENT vbum1=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
sta {m1}
//FRAGMENT vwum1=_word_pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1_neq_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bne {la1}
lda {m1}
cmp {m2}
bne {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)_neq__deref_pbuc3_then_la1
lda {c3}
ldy {c2}
cmp {c1},y
bne {la1}
//FRAGMENT vwum1_le_0_then_la1
lda {m1}
bne !+
lda {m1}+1
beq {la1}
!:
//FRAGMENT pbuz1_neq_pbuz2_then_la1
lda {z1}+1
cmp {z2}+1
bne {la1}
lda {z1}
cmp {z2}
bne {la1}
//FRAGMENT _deref_pbuz1=vbuc1
lda #{c1}
ldy #0
sta ({z1}),y
//FRAGMENT pwsz1_derefidx_vbuc1=vwsc2
ldy #{c1}
lda #<{c2}
sta ({z1}),y
iny
lda #>{c2}
sta ({z1}),y
//FRAGMENT _deref_pbuz1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
ldy #0
sta ({z1}),y
//FRAGMENT pbuz1=_inc_pbuz2
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT vbsm1=_sbyte_vwum2
lda {m2}
sta {m1}
//FRAGMENT vbsm1=_inc_vbsm1
inc {m1}
//FRAGMENT vbsm1=vbsm2_minus_vbsm3
lda {m2}
sec
sbc {m3}
sta {m1}
//FRAGMENT vbsm1_ge_0_then_la1
lda {m1}
cmp #0
bpl {la1}
//FRAGMENT 0_neq_vbsm1_then_la1
lda {m1}
cmp #0
bne {la1}
//FRAGMENT vwum1_ge_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bne !+
lda {m2}
cmp {m1}
beq {la1}
!:
bcc {la1}
//FRAGMENT vdum1=_dword_vwum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
//FRAGMENT vwum1_neq_0_then_la1
lda {m1}
ora {m1}+1
bne {la1}
//FRAGMENT vbum1=vwum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
//FRAGMENT vdum1=vdum1_plus_vdum2
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
lda {m1}+2
adc {m2}+2
sta {m1}+2
lda {m1}+3
adc {m2}+3
sta {m1}+3
//FRAGMENT vwum1=vwum1_ror_1
lsr {m1}+1
ror {m1}
//FRAGMENT vdum1=vdum1_rol_1
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
//FRAGMENT vbum1_neq_0_then_la1
lda {m1}
bne {la1}
//FRAGMENT vwum1=vwum1_plus_vwum2
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT vbum1=vbum1_ror_1
lsr {m1}
//FRAGMENT vwum1=vwum1_rol_1
asl {m1}
rol {m1}+1
//FRAGMENT pwuz1_derefidx_vbuc1=_inc_pwuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
clc
adc #1
sta ({z1}),y
bne !+
iny
lda ({z1}),y
adc #0
sta ({z1}),y
!:
//FRAGMENT 0_neq_pwuz1_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y
bne {la1}
iny
lda ({z1}),y
bne {la1}
//FRAGMENT 0_neq__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
cmp #0
bne {la1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_rol_4
ldy {m2}
lda {c1},y
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=vbum2_bor_pbuc1_derefidx_vbum3
lda {m2}
ldy {m3}
ora {c1},y
sta {m1}
//FRAGMENT vwum1=vwum2_plus__deref_pwuc1
clc
lda {c1}
adc {m2}
sta {m1}
lda {c1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT pwsz1_derefidx_vbuc1=vbsc2
NO_SYNTHESIS
//FRAGMENT pwsz1_derefidx_vbuc1=vwuc2
NO_SYNTHESIS
//FRAGMENT pwuz1_derefidx_vbuc1=_deref_pwuc2
ldy #{c1}
lda {c2}
sta ({z1}),y
iny
lda {c2}+1
sta ({z1}),y
//FRAGMENT _deref_pwuz1=_deref_pwuc1
ldy #0
lda {c1}
sta ({z1}),y
iny
lda {c1}+1
sta ({z1}),y
//FRAGMENT 0_neq_pbuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT vwum1=vwum1_minus_vwum2
lda {m1}
sec
sbc {m2}
sta {m1}
lda {m1}+1
sbc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_bor_vbuc1
lda #{c1}
ora {m1}
sta {m1}
//FRAGMENT pwuz1_derefidx_vbuc1=_dec_pwuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
sec
sbc #1
sta ({z1}),y
iny
lda ({z1}),y
sbc #0
sta ({z1}),y
//FRAGMENT _deref_pwuc1=_dec__deref_pwuc1
lda {c1}
bne !+
dec {c1}+1
!:
dec {c1}
//FRAGMENT pwuz1=pwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT 0_neq__deref_pwuz1_then_la1
ldy #0
lda ({z1}),y
iny
ora ({z1}),y
bne {la1}
//FRAGMENT pwuz1_derefidx_vbuc1=_deref_pwuz2
ldy #{c1}
sty $ff
ldy #1
lda ({z2}),y
pha
dey
lda ({z2}),y
ldy $ff
sta ({z1}),y
iny
pla
sta ({z1}),y
//FRAGMENT vwum1_le_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bne !+
lda {m1}
cmp {m2}
beq {la1}
!:
bcc {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)_lt__deref_pbuc3_then_la1
ldy {c2}
lda {c1},y
cmp {c3}
bcc {la1}
//FRAGMENT 0_neq_pbuc1_derefidx_(_deref_pbuc2)_then_la1
ldy {c2}
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT vbum1_le_vbuc1_then_la1
lda #{c1}
cmp {m1}
bcs {la1}
//FRAGMENT vbum1=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
//FRAGMENT _deref_pwuz1_neq_pwuz2_derefidx_vbuc1_then_la1
ldy #{c1}
sty $ff
lda ({z2}),y
ldy #0
cmp ({z1}),y
bne {la1}
iny
lda ({z1}),y
ldy $ff
iny
cmp ({z2}),y
bne {la1}
//FRAGMENT vwum1_neq__deref_pwuz2_then_la1
ldy #1
lda {m1}+1
cmp ({z2}),y
bne {la1}
dey
lda {m1}
cmp ({z2}),y
bne {la1}
//FRAGMENT _deref_pwuz1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
pha
iny
lda ({z2}),y
ldy #1
sta ({z1}),y
dey
pla
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta ({z1}),y
iny
lda ({z2}),y
sta ({z1}),y
//FRAGMENT vbum1_le_vbum2_then_la1
lda {m2}
cmp {m1}
bcs {la1}
//FRAGMENT vbum1=vbum2_minus_1
ldx {m2}
dex
stx {m1}
//FRAGMENT vwum1=vbum2_rol__deref_pbuc1
lda {m2}
ldy {c1}
sta {m1}
lda #0
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=_deref_pwuc1_plus_vwum2
clc
lda {c1}
adc {m2}
sta {m1}
lda {c1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vbum2
lda {m2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwuz1=vwum2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {z1}
lda {m2}+1
adc {m3}+1
sta {z1}+1
//FRAGMENT vbum1=_lo_pbuz2
lda {z2}
sta {m1}
//FRAGMENT vbum1=_hi_pbuz2
lda {z2}+1
sta {m1}
//FRAGMENT vwum1_lt__deref_pbuc1_then_la1
ldy {c1}
lda {m1}+1
bne !+
sty $ff
lda {m1}
cmp $ff
bcc {la1}
!:
//FRAGMENT vbum1=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_band_vbuc1
lda #{c1}
and {m1}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_pbuc1_derefidx_vbum1
lda {m2}
ldy {m1}
ora {c1},y
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum1
ldy {m1}
lda {c1},y
sta {m1}
//FRAGMENT vbsm1=vbsm1_plus_vbsm2
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_rol_1
asl {m1}
//FRAGMENT vbum1=vbum2_plus_vbum1
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT vwum1=vwum2_minus_vwum1
lda {m2}
sec
sbc {m1}
sta {m1}
lda {m2}+1
sbc {m1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_minus_1
lda {m1}
sec
sbc #1
sta {m1}
lda {m1}+1
sbc #0
sta {m1}+1
//FRAGMENT vwum1=vwum1_rol_3
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT pbuz1=pbuz1_plus_vwuc1
clc
lda {z1}
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=vbum1_ror_5
lda {m1}
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=vbum1_ror_2
lda {m1}
lsr
lsr
sta {m1}
//FRAGMENT pbuz1=pbuz1_minus_vwuc1
lda {z1}
sec
sbc #<{c1}
sta {z1}
lda {z1}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT pwuz1=pwuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbum1=vbuc1_minus_vbum1
lda #{c1}
sec
sbc {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_ror_vbum2
lda {m1}
ldy {m2}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_plus_vbsm1
ldx {m1}
ldy #{c1}
lda ({z2}),y
stx $ff
clc
adc $ff
sta {m1}
//FRAGMENT vdum1=vdum1_ror_1
lsr {m1}+3
ror {m1}+2
ror {m1}+1
ror {m1}
//FRAGMENT vdum1=vwuz2_plus_vdum1
lda {m1}
clc
adc {z2}
sta {m1}
lda {m1}+1
adc {z2}+1
sta {m1}+1
lda {m1}+2
adc #0
sta {m1}+2
lda {m1}+3
adc #0
sta {m1}+3
//FRAGMENT vbsm1=vbsm1_minus_vbsm2
lda {m1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vwum1=vwum1_bor_vwum2
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_plus_pbsz2_derefidx_vbuc1
ldy #{c1}
clc
lda ({z2}),y
adc {m1}
sta {m1}
lda ({z2}),y
ora #$7f
bmi !+
lda #0
!:
adc {m1}+1
sta {m1}+1
//FRAGMENT vbum1=vbuc1_rol_vbum1
lda #{c1}
ldy {m1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbum1=vbum1_ror_4
lda {m1}
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=vbum1_ror_6
lda {m1}
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vwum1=vwum1_rol__deref_pbuc1
ldy {c1}
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwum1_plus_1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vwum1=vwum2_bor_vwum1
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_band_vwuc1
lda {m1}
and #<{c1}
sta {m1}
lda {m1}+1
and #>{c1}
sta {m1}+1
//FRAGMENT vbum1=vbum2_bor_vbum1
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vwum1=vwuz2_plus_vwum1
lda {m1}
clc
adc {z2}
sta {m1}
lda {m1}+1
adc {z2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_plus_vwuc1
clc
lda {m1}
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=vbum1_rol_3
lda {m1}
asl
asl
asl
sta {m1}
//FRAGMENT vwum1=vwum1_minus_vbuc1
sec
lda {m1}
sbc #{c1}
sta {m1}
lda {m1}+1
sbc #0
sta {m1}+1
//FRAGMENT vbum1=vbum1_bor_vbum2
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_pwuc1_derefidx_vbum2
ldy {m2}
clc
lda {m1}
adc {c1},y
sta {m1}
lda {m1}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuc1_plus_vwum1
clc
lda {c1}
adc {m1}
sta {m1}
lda {c1}+1
adc {m1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_ror_3
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwum1=vwuc1_plus_vwum1
clc
lda {m1}
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum1_plus_vbum2
lda {m2}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vwum1=vwum2_plus_vwum1
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT vbum1=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=_deref_pbuc1
lda {c1}
//FRAGMENT vbuxx=_deref_pbuc1
ldx {c1}
//FRAGMENT vbum1=vbuaa
sta {m1}
//FRAGMENT vbuaa=vbum1
lda {m1}
//FRAGMENT vbuxx=vbum1
ldx {m1}
//FRAGMENT _deref_pbuc1=vbuxx
stx {c1}
//FRAGMENT vbuaa=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
//FRAGMENT vbuxx=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
tax
//FRAGMENT vbuyy=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
tay
//FRAGMENT 0_neq_vbuaa_then_la1
cmp #0
bne {la1}
//FRAGMENT vbuaa_lt__deref_pbuc1_then_la1
cmp {c1}
bcc {la1}
//FRAGMENT vbuaa=_deref_pbuc1_minus_1
lda {c1}
sec
sbc #1
//FRAGMENT vbum1=vbuxx
stx {m1}
//FRAGMENT vbuaa_lt_vbuc1_then_la1
cmp #{c1}
bcc {la1}
//FRAGMENT 0_eq_vbuaa_then_la1
cmp #0
beq {la1}
//FRAGMENT vbuaa=vbum1_rol_1
lda {m1}
asl
//FRAGMENT vbuxx=vbum1_rol_1
lda {m1}
asl
tax
//FRAGMENT vbuyy=vbum1_rol_1
lda {m1}
asl
tay
//FRAGMENT vbum1=vbuaa_rol_1
asl
sta {m1}
//FRAGMENT vbuaa=vbuaa_rol_1
asl
//FRAGMENT vbuxx=vbuaa_rol_1
asl
tax
//FRAGMENT vbuyy=vbuaa_rol_1
asl
tay
//FRAGMENT vbum1=vbuxx_rol_1
txa
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_rol_1
txa
asl
//FRAGMENT vbuxx=vbuxx_rol_1
txa
asl
tax
//FRAGMENT vbuyy=vbuxx_rol_1
txa
asl
tay
//FRAGMENT vbum1=vbuyy_rol_1
tya
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_rol_1
tya
asl
//FRAGMENT vbuxx=vbuyy_rol_1
tya
asl
tax
//FRAGMENT vbuyy=vbuyy_rol_1
tya
asl
tay
//FRAGMENT pssz1=qssc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT pssz1=qssc1_derefidx_vbuxx
lda {c1},x
sta {z1}
lda {c1}+1,x
sta {z1}+1
//FRAGMENT pssz1=qssc1_derefidx_vbuyy
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
tay
//FRAGMENT 0_eq_vbuxx_then_la1
cpx #0
beq {la1}
//FRAGMENT vbsaa=pbsz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
//FRAGMENT vbsxx=pbsz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
tax
//FRAGMENT vbsyy=pbsz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
tay
//FRAGMENT vbuxx_eq_0_then_la1
cpx #0
beq {la1}
//FRAGMENT vbuxx_eq_vbuc1_then_la1
cpx #{c1}
beq {la1}
//FRAGMENT vbsm1=vbsm2_plus_vbsxx
txa
clc
adc {m2}
sta {m1}
//FRAGMENT vbsaa=vbsm1_plus_vbsm2
lda {m1}
clc
adc {m2}
//FRAGMENT vbsaa=vbsm1_plus_vbsxx
txa
clc
adc {m1}
//FRAGMENT vbsxx=vbsm1_plus_vbsm2
lda {m1}
clc
adc {m2}
tax
//FRAGMENT vbsxx=vbsm1_plus_vbsxx
txa
clc
adc {m1}
tax
//FRAGMENT vbsyy=vbsm1_plus_vbsm2
lda {m1}
clc
adc {m2}
tay
//FRAGMENT vbsyy=vbsm1_plus_vbsxx
txa
clc
adc {m1}
tay
//FRAGMENT vbsm1=vbsxx_plus_vbsm2
txa
clc
adc {m2}
sta {m1}
//FRAGMENT vbsm1=vbsxx_plus_vbsxx
txa
asl
sta {m1}
//FRAGMENT vbsaa=vbsxx_plus_vbsm1
txa
clc
adc {m1}
//FRAGMENT vbsaa=vbsxx_plus_vbsxx
txa
asl
//FRAGMENT vbsxx=vbsxx_plus_vbsm1
txa
clc
adc {m1}
tax
//FRAGMENT vbsxx=vbsxx_plus_vbsxx
txa
asl
tax
//FRAGMENT vbsyy=vbsxx_plus_vbsm1
txa
clc
adc {m1}
tay
//FRAGMENT vbsyy=vbsxx_plus_vbsxx
txa
asl
tay
//FRAGMENT vbsxx_lt_vbsc1_then_la1
txa
sec
sbc #{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbsyy_lt_vbsc1_then_la1
tya
sec
sbc #{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbsaa=vbsm1_ror_4
lda {m1}
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
//FRAGMENT vbsxx=vbsm1_ror_4
lda {m1}
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tax
//FRAGMENT vbsyy=vbsm1_ror_4
lda {m1}
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tay
//FRAGMENT vbsm1=vbsxx_ror_4
txa
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
sta {m1}
//FRAGMENT vbsaa=vbsxx_ror_4
txa
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
//FRAGMENT vbsxx=vbsxx_ror_4
txa
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tax
//FRAGMENT vbsyy=vbsxx_ror_4
txa
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tay
//FRAGMENT vbsm1=vbsyy_ror_4
tya
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
sta {m1}
//FRAGMENT vbsaa=vbsyy_ror_4
tya
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
//FRAGMENT vbsxx=vbsyy_ror_4
tya
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tax
//FRAGMENT vbsyy=vbsyy_ror_4
tya
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tay
//FRAGMENT vwsm1=vwsm1_plus_vbsaa
pha
clc
adc {m1}
sta {m1}
pla
ora #$7f
bmi !+
lda #0
!:
adc {m1}+1
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_plus_vbsxx
txa
pha
clc
adc {m1}
sta {m1}
pla
ora #$7f
bmi !+
lda #0
!:
adc {m1}+1
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_plus_vbsyy
tya
pha
clc
adc {m1}
sta {m1}
pla
ora #$7f
bmi !+
lda #0
!:
adc {m1}+1
sta {m1}+1
//FRAGMENT vbsxx=vbsxx_band_vbsc1
txa
and #{c1}
tax
//FRAGMENT vbsyy=vbsyy_band_vbsc1
tya
and #{c1}
tay
//FRAGMENT vbsxx_gt_vbsc1_then_la1
txa
sec
sbc #{c1}
beq !e+
bvc !+
eor #$80
!:
bpl {la1}
!e:
//FRAGMENT vbsyy_gt_vbsc1_then_la1
tya
sec
sbc #{c1}
beq !e+
bvc !+
eor #$80
!:
bpl {la1}
!e:
//FRAGMENT vbsm1=_neg_vbsxx
txa
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT vbsm1=_neg_vbsyy
tya
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT vbsaa=_neg_vbsm1
lda {m1}
eor #$ff
clc
adc #$01
//FRAGMENT vbsaa=_neg_vbsxx
txa
eor #$ff
clc
adc #$01
//FRAGMENT vbsaa=_neg_vbsyy
tya
eor #$ff
clc
adc #$01
//FRAGMENT vbsxx=_neg_vbsm1
lda {m1}
eor #$ff
clc
adc #$01
tax
//FRAGMENT vbsxx=_neg_vbsxx
txa
eor #$ff
clc
adc #$01
tax
//FRAGMENT vbsxx=_neg_vbsyy
tya
eor #$ff
clc
adc #$01
tax
//FRAGMENT vbsyy=_neg_vbsm1
lda {m1}
eor #$ff
clc
adc #$01
tay
//FRAGMENT vbsyy=_neg_vbsxx
txa
eor #$ff
clc
adc #$01
tay
//FRAGMENT vbsyy=_neg_vbsyy
tya
eor #$ff
clc
adc #$01
tay
//FRAGMENT vbsm1=vbsaa_ror_4
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
sta {m1}
//FRAGMENT vbsaa=vbsaa_ror_4
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
//FRAGMENT vbsxx=vbsaa_ror_4
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tax
//FRAGMENT vbsyy=vbsaa_ror_4
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
cmp #$80
ror
tay
//FRAGMENT vwsm1=vwsm1_minus_vbsaa
sta $fe
ora #$7f
bmi !+
lda #0
!:
sta $ff
sec
lda {m1}
sbc $fe
sta {m1}
lda {m1}+1
sbc $ff
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_minus_vbsxx
txa
sta $fe
ora #$7f
bmi !+
lda #0
!:
sta $ff
sec
lda {m1}
sbc $fe
sta {m1}
lda {m1}+1
sbc $ff
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_minus_vbsyy
tya
sta $fe
ora #$7f
bmi !+
lda #0
!:
sta $ff
sec
lda {m1}
sbc $fe
sta {m1}
lda {m1}+1
sbc $ff
sta {m1}+1
//FRAGMENT vbsaa=vbsm1_band_vbsc1
lda #{c1}
and {m1}
//FRAGMENT vbsxx=vbsm1_band_vbsc1
lda #{c1}
and {m1}
tax
//FRAGMENT vbsyy=vbsm1_band_vbsc1
lda #{c1}
and {m1}
tay
//FRAGMENT vbsm1=vbsxx_band_vbsc1
txa
and #{c1}
sta {m1}
//FRAGMENT vbsaa=vbsxx_band_vbsc1
txa
and #{c1}
//FRAGMENT vbsyy=vbsxx_band_vbsc1
txa
and #{c1}
tay
//FRAGMENT vbsm1=vbsyy_band_vbsc1
tya
and #{c1}
sta {m1}
//FRAGMENT vbsaa=vbsyy_band_vbsc1
tya
and #{c1}
//FRAGMENT vbsxx=vbsyy_band_vbsc1
tya
and #{c1}
tax
//FRAGMENT vbsm1=_neg_vbsaa
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT vbsxx=_neg_vbsaa
eor #$ff
clc
adc #$01
tax
//FRAGMENT vbsyy=_neg_vbsaa
eor #$ff
clc
adc #$01
tay
//FRAGMENT pbuz1_derefidx_vbuc1=vbuxx
ldy #{c1}
txa
sta ({z1}),y
//FRAGMENT pbsz1_derefidx_vbuc1=vbsxx
ldy #{c1}
txa
sta ({z1}),y
//FRAGMENT vbuxx_neq_vbuc1_then_la1
cpx #{c1}
bne {la1}
//FRAGMENT vbsaa=vbsm1
lda {m1}
//FRAGMENT vbsxx=vbsm1
ldx {m1}
//FRAGMENT vbsm1=vbsaa
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbuaa
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbuxx
txa
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbuyy
tya
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbuxx_plus_vbum2
txa
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbum1=vbuxx_plus_vbuxx
txa
asl
sta {m1}
//FRAGMENT vbum1=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
//FRAGMENT vbuaa=vbum1_plus_vbuaa
clc
adc {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuxx
txa
clc
adc {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuyy
tya
clc
adc {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbum1
txa
clc
adc {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
//FRAGMENT vbuaa=vbuxx_plus_vbuxx
txa
asl
//FRAGMENT vbuaa=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
tax
//FRAGMENT vbuxx=vbum1_plus_vbuaa
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbum1_plus_vbuxx
txa
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbum1_plus_vbuyy
tya
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbuxx_plus_vbum1
txa
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
tax
//FRAGMENT vbuxx=vbuxx_plus_vbuxx
txa
asl
tax
//FRAGMENT vbuxx=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
tay
//FRAGMENT vbuyy=vbum1_plus_vbuaa
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbum1_plus_vbuxx
txa
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbum1_plus_vbuyy
tya
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbuxx_plus_vbum1
txa
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
tay
//FRAGMENT vbuyy=vbuxx_plus_vbuxx
txa
asl
tay
//FRAGMENT vbuyy=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
tay
//FRAGMENT vbuxx=vbum1_band_vbuc1
lda #{c1}
and {m1}
tax
//FRAGMENT vbum1=vbuaa_band_vbuc1
and #{c1}
sta {m1}
//FRAGMENT vbuxx=vbuaa_band_vbuc1
and #{c1}
tax
//FRAGMENT vbum1=vbuxx_band_vbuc1
txa
and #{c1}
sta {m1}
//FRAGMENT vbuxx=vbuxx_band_vbuc1
txa
and #{c1}
tax
//FRAGMENT vbum1=vbuyy_band_vbuc1
tya
and #{c1}
sta {m1}
//FRAGMENT vbuxx=vbuyy_band_vbuc1
tya
and #{c1}
tax
//FRAGMENT vbuaa=_deref_pbuc1_ror_7
lda {c1}
rol
rol
and #$01
//FRAGMENT vbuxx=_deref_pbuc1_ror_7
lda {c1}
rol
rol
and #$01
tax
//FRAGMENT vbuyy=_deref_pbuc1_ror_7
lda {c1}
rol
rol
and #$01
tay
//FRAGMENT vbum1=vbuc1_rol_vbuaa
tay
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbum1=vbuc1_rol_vbuxx
lda #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
sta {m1}
//FRAGMENT vbum1=vbuc1_rol_vbuyy
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuc1_rol_vbum1
lda #{c1}
ldy {m1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuaa=vbuc1_rol_vbuaa
tay
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuaa=vbuc1_rol_vbuxx
lda #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
//FRAGMENT vbuaa=vbuc1_rol_vbuyy
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuc1_rol_vbum1
lda #{c1}
ldx {m1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuxx=vbuc1_rol_vbuaa
tax
lda #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuxx=vbuc1_rol_vbuxx
lda #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuxx=vbuc1_rol_vbuyy
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuc1_rol_vbum1
lda #{c1}
ldy {m1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuyy=vbuc1_rol_vbuaa
tay
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuyy=vbuc1_rol_vbuxx
lda #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tay
//FRAGMENT vbuyy=vbuc1_rol_vbuyy
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT _deref_pbuc1=vbuaa
sta {c1}
//FRAGMENT vbuaa=_deref_pbuz1_band_vbuc1
lda #{c1}
ldy #0
and ({z1}),y
//FRAGMENT vbuxx=_deref_pbuz1_band_vbuc1
lda #{c1}
ldy #0
and ({z1}),y
tax
//FRAGMENT vbuyy=_deref_pbuz1_band_vbuc1
lda #{c1}
ldy #0
and ({z1}),y
tay
//FRAGMENT vbuaa=vbum1_ror_4
lda {m1}
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbum1_ror_4
lda {m1}
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbum1_ror_4
lda {m1}
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuaa_ror_4
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuaa_ror_4
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuaa_ror_4
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuaa_ror_4
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
tay
//FRAGMENT vwum1=pwuc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx
lda {c1},x
sta {m1}
lda {c1}+1,x
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vbuaa=vbum1_ror_6
lda {m1}
rol
rol
rol
and #$03
//FRAGMENT vbuxx=vbum1_ror_6
lda {m1}
rol
rol
rol
and #$03
tax
//FRAGMENT vbuyy=vbum1_ror_6
lda {m1}
rol
rol
rol
and #$03
tay
//FRAGMENT vbum1=vbuaa_ror_6
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbuaa=vbuaa_ror_6
rol
rol
rol
and #$03
//FRAGMENT vbuxx=vbuaa_ror_6
rol
rol
rol
and #$03
tax
//FRAGMENT vbuyy=vbuaa_ror_6
rol
rol
rol
and #$03
tay
//FRAGMENT vbum1=vbuxx_ror_6
txa
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_6
txa
rol
rol
rol
and #$03
//FRAGMENT vbuxx=vbuxx_ror_6
txa
rol
rol
rol
and #$03
tax
//FRAGMENT vbuyy=vbuxx_ror_6
txa
rol
rol
rol
and #$03
tay
//FRAGMENT vbum1=vbuyy_ror_6
tya
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_6
tya
rol
rol
rol
and #$03
//FRAGMENT vbuxx=vbuyy_ror_6
tya
rol
rol
rol
and #$03
tax
//FRAGMENT vbuyy=vbuyy_ror_6
tya
rol
rol
rol
and #$03
tay
//FRAGMENT pbuc1_derefidx_vbuaa=vbuc2
tay
lda #{c2}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbuc2
lda #{c2}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuc2
lda #{c2}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbum1
tay
lda {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbum1
lda {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbum1
lda {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbuaa
ldy {m1}
sta {c1},y
//FRAGMENT pbuz1=qbuc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT pbuz1=qbuc1_derefidx_vbuxx
lda {c1},x
sta {z1}
lda {c1}+1,x
sta {z1}+1
//FRAGMENT pbuz1=qbuc1_derefidx_vbuyy
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT _deref_pbuz1=vbuxx
txa
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=vbuyy
tya
ldy #0
sta ({z1}),y
//FRAGMENT vbuaa_le__deref_pbuc1_then_la1
ldy {c1}
sta $ff
cpy $ff
bcs {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuxx
ldy {c2}
txa
sta {c1},y
//FRAGMENT vwum1=_word_vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbuaa=_deref_pbuc1_rol_1
lda {c1}
asl
//FRAGMENT vbuxx=_deref_pbuc1_rol_1
lda {c1}
asl
tax
//FRAGMENT vbuyy=_deref_pbuc1_rol_1
lda {c1}
asl
tay
//FRAGMENT pwuc1_derefidx_vbuaa=vwum1
tay
lda {m1}
sta {c1},y
lda {m1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=vwum1
lda {m1}
sta {c1},x
lda {m1}+1
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=vwum1
lda {m1}
sta {c1},y
lda {m1}+1
sta {c1}+1,y
//FRAGMENT vbuaa=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
//FRAGMENT vbuxx=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuaa_rol_4
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuaa_rol_4
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuaa_rol_4
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuaa_rol_4
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuxx_rol_4
txa
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_rol_4
txa
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuxx_rol_4
txa
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuxx_rol_4
txa
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuyy_rol_4
tya
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_rol_4
tya
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuyy_rol_4
tya
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuyy_rol_4
tya
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuaa_plus_vbum2
clc
adc {m2}
sta {m1}
//FRAGMENT vbuaa=vbuaa_plus_vbum1
clc
adc {m1}
//FRAGMENT vbuxx=vbuaa_plus_vbum1
clc
adc {m1}
tax
//FRAGMENT vbuyy=vbuaa_plus_vbum1
clc
adc {m1}
tay
//FRAGMENT vbum1=vbuyy_plus_vbum2
tya
clc
adc {m2}
sta {m1}
//FRAGMENT vbuaa=vbuyy_plus_vbum1
tya
clc
adc {m1}
//FRAGMENT vbuxx=vbuyy_plus_vbum1
tya
clc
adc {m1}
tax
//FRAGMENT vbuyy=vbuyy_plus_vbum1
tya
clc
adc {m1}
tay
//FRAGMENT vbum1=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
//FRAGMENT vbuxx=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
tay
//FRAGMENT vbum1=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
tay
//FRAGMENT vbum1=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
tay
//FRAGMENT vbum1=vbuyy_plus_vbuyy
tya
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_plus_vbuyy
tya
asl
//FRAGMENT vbuxx=vbuyy_plus_vbuyy
tya
asl
tax
//FRAGMENT vbuyy=vbuyy_plus_vbuyy
tya
asl
tay
//FRAGMENT pssz1=pssc1_plus_vbuaa
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
//FRAGMENT pssz1=pssc1_plus_vbuxx
txa
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
//FRAGMENT pssz1=pssc1_plus_vbuyy
tya
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
//FRAGMENT vbuaa=_byte1_vwum1
lda {m1}+1
//FRAGMENT vbuxx=_byte1_vwum1
ldx {m1}+1
//FRAGMENT vbuaa=vbum1_ror_2
lda {m1}
lsr
lsr
//FRAGMENT vbuxx=vbum1_ror_2
lda {m1}
lsr
lsr
tax
//FRAGMENT vbuyy=vbum1_ror_2
lda {m1}
lsr
lsr
tay
//FRAGMENT vbum1=vbuaa_ror_2
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuaa_ror_2
lsr
lsr
//FRAGMENT vbuxx=vbuaa_ror_2
lsr
lsr
tax
//FRAGMENT vbuyy=vbuaa_ror_2
lsr
lsr
tay
//FRAGMENT vbum1=vbuxx_ror_2
txa
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_2
txa
lsr
lsr
//FRAGMENT vbuxx=vbuxx_ror_2
txa
lsr
lsr
tax
//FRAGMENT vbuyy=vbuxx_ror_2
txa
lsr
lsr
tay
//FRAGMENT vbum1=vbuyy_ror_2
tya
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_2
tya
lsr
lsr
//FRAGMENT vbuxx=vbuyy_ror_2
tya
lsr
lsr
tax
//FRAGMENT vbuyy=vbuyy_ror_2
tya
lsr
lsr
tay
//FRAGMENT vbuaa=vbum1_ror_5
lda {m1}
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbum1_ror_5
lda {m1}
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbum1_ror_5
lda {m1}
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuaa_eq_vbuc1_then_la1
cmp #{c1}
beq {la1}
//FRAGMENT vbuaa=_deref_pbuz1
ldy #0
lda ({z1}),y
//FRAGMENT vbuxx=_deref_pbuz1
ldy #0
lda ({z1}),y
tax
//FRAGMENT vbuyy=_deref_pbuz1
ldy #0
lda ({z1}),y
tay
//FRAGMENT vbuaa=_byte0_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte0_vwum1
ldx {m1}
//FRAGMENT vbum1=vbuxx_bor_vbuc1
txa
ora #{c1}
sta {m1}
//FRAGMENT vbum1=vbuyy_bor_vbuc1
tya
ora #{c1}
sta {m1}
//FRAGMENT vbuaa=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
//FRAGMENT vbuaa=vbuxx_bor_vbuc1
txa
ora #{c1}
//FRAGMENT vbuaa=vbuyy_bor_vbuc1
tya
ora #{c1}
//FRAGMENT vbuxx=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
tax
//FRAGMENT vbuxx=vbuxx_bor_vbuc1
txa
ora #{c1}
tax
//FRAGMENT vbuxx=vbuyy_bor_vbuc1
tya
ora #{c1}
tax
//FRAGMENT vbuyy=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
tay
//FRAGMENT vbuyy=vbuxx_bor_vbuc1
txa
ora #{c1}
tay
//FRAGMENT vbuyy=vbuyy_bor_vbuc1
tya
ora #{c1}
tay
//FRAGMENT vbuaa=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
//FRAGMENT vbuxx=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
tax
//FRAGMENT vbuyy=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
tay
//FRAGMENT vbum1=vbuaa_bor_vbum2
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuxx_bor_vbum2
txa
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuyy_bor_vbum2
tya
ora {m2}
sta {m1}
//FRAGMENT vbuaa=vbum1_bor_vbum2
lda {m1}
ora {m2}
//FRAGMENT vbuaa=vbuaa_bor_vbum1
ora {m1}
//FRAGMENT vbuaa=vbuxx_bor_vbum1
txa
ora {m1}
//FRAGMENT vbuaa=vbuyy_bor_vbum1
tya
ora {m1}
//FRAGMENT vbuxx=vbum1_bor_vbum2
lda {m1}
ora {m2}
tax
//FRAGMENT vbuxx=vbuaa_bor_vbum1
ora {m1}
tax
//FRAGMENT vbuxx=vbuxx_bor_vbum1
txa
ora {m1}
tax
//FRAGMENT vbuxx=vbuyy_bor_vbum1
tya
ora {m1}
tax
//FRAGMENT vbuyy=vbum1_bor_vbum2
lda {m1}
ora {m2}
tay
//FRAGMENT vbuyy=vbuaa_bor_vbum1
ora {m1}
tay
//FRAGMENT vbuyy=vbuxx_bor_vbum1
txa
ora {m1}
tay
//FRAGMENT vbuyy=vbuyy_bor_vbum1
tya
ora {m1}
tay
//FRAGMENT vbum1=vbum2_bor_vbuxx
txa
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuaa_bor_vbuxx
stx $ff
ora $ff
sta {m1}
//FRAGMENT vbum1=vbuxx_bor_vbuxx
stx {m1}
//FRAGMENT vbum1=vbuaa_bor_vbuc1
ora #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_vbuc1
ora #{c1}
//FRAGMENT vbuxx=vbuaa_bor_vbuc1
ora #{c1}
tax
//FRAGMENT vbuyy=vbuaa_bor_vbuc1
ora #{c1}
tay
//FRAGMENT vbuxx_lt_vbum1_then_la1
cpx {m1}
bcc {la1}
//FRAGMENT pwuz1_derefidx_vbuxx=vwum2
txa
tay
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuyy=vwum2
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT vwum1=_word_vbuaa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_vbuyy
tya
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbum1=vbum2_bor_vbuyy
tya
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuaa_bor_vbuyy
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbum1_ge_vbuaa_then_la1
ldy {m1}
sta $ff
cpy $ff
bcs {la1}
//FRAGMENT vbum1=vbum1_minus_vbuaa
eor #$ff
sec
adc {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_minus_vbuxx
txa
eor #$ff
sec
adc {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_minus_vbuyy
tya
eor #$ff
sec
adc {m1}
sta {m1}
//FRAGMENT vbuxx=vbuxx_minus_vbum1
txa
sec
sbc {m1}
tax
//FRAGMENT vbuxx=vbuxx_minus_vbuaa
sta $ff
txa
sec
sbc $ff
tax
//FRAGMENT vbuxx=vbuxx_minus_vbuxx
lda #0
tax
//FRAGMENT vbuxx=vbuxx_minus_vbuyy
txa
sty $ff
sec
sbc $ff
tax
//FRAGMENT vwum1=pwuz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vbuaa=_lo_vwum1
lda {m1}
//FRAGMENT vbuxx=_lo_vwum1
ldx {m1}
//FRAGMENT vbuaa=_hi_vwum1
lda {m1}+1
//FRAGMENT vbuxx=_hi_vwum1
ldx {m1}+1
//FRAGMENT vbum1=vbuxx_rol_3
txa
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbum1_rol_3
lda {m1}
asl
asl
asl
//FRAGMENT vbuaa=vbuxx_rol_3
txa
asl
asl
asl
//FRAGMENT vbuxx=vbum1_rol_3
lda {m1}
asl
asl
asl
tax
//FRAGMENT vbuxx=vbuxx_rol_3
txa
asl
asl
asl
tax
//FRAGMENT vbuyy=vbum1_rol_3
lda {m1}
asl
asl
asl
tay
//FRAGMENT vbuyy=vbuxx_rol_3
txa
asl
asl
asl
tay
//FRAGMENT vbum1=vbum2_bor_vbuaa
ora {m2}
sta {m1}
//FRAGMENT vbuaa=vbum1_bor_vbuaa
ora {m1}
//FRAGMENT vbuxx=vbum1_bor_vbuaa
ora {m1}
tax
//FRAGMENT vbuyy=vbum1_bor_vbuaa
ora {m1}
tay
//FRAGMENT vbum1=vbuxx_bor_vbuaa
stx $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuxx_bor_vbuaa
stx $ff
ora $ff
//FRAGMENT vbuxx=vbuxx_bor_vbuaa
stx $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuxx_bor_vbuaa
stx $ff
ora $ff
tay
//FRAGMENT vbum1=vbuyy_bor_vbuaa
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuyy_bor_vbuaa
sty $ff
ora $ff
//FRAGMENT vbuxx=vbuyy_bor_vbuaa
sty $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuyy_bor_vbuaa
sty $ff
ora $ff
tay
//FRAGMENT vbuaa=vbum1_bor_vbuxx
txa
ora {m1}
//FRAGMENT vbuxx=vbum1_bor_vbuxx
txa
ora {m1}
tax
//FRAGMENT vbuyy=vbum1_bor_vbuxx
txa
ora {m1}
tay
//FRAGMENT vbuaa=_lo_vwsm1
lda {m1}
//FRAGMENT vbuxx=_lo_vwsm1
ldx {m1}
//FRAGMENT vbuaa=_hi_vwsm1
lda {m1}+1
//FRAGMENT vbuxx=_hi_vwsm1
ldx {m1}+1
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1_bxor_vbuc2
lda #{c2}
ldy #{c1}
eor ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1_bxor_vbuc2
lda #{c2}
ldy #{c1}
eor ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1_bxor_vbuc2
lda #{c2}
ldy #{c1}
eor ({z1}),y
tay
//FRAGMENT pbuz1_derefidx_vbuc1=vbuaa
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbuyy
tya
ldy #{c1}
sta ({z1}),y
//FRAGMENT vbuaa=vbuc1_plus__deref_pbuc2
lda #{c1}
clc
adc {c2}
//FRAGMENT vbuxx=vbuc1_plus__deref_pbuc2
lda #{c1}
clc
adc {c2}
tax
//FRAGMENT vbuyy=vbuc1_plus__deref_pbuc2
lda #{c1}
clc
adc {c2}
tay
//FRAGMENT vbsxx_lt_0_then_la1
cpx #0
bmi {la1}
//FRAGMENT vbuaa=vbum1_band_vbuc1
lda #{c1}
and {m1}
//FRAGMENT vbuaa=vbuxx_band_vbuc1
txa
and #{c1}
//FRAGMENT vbuyy=vbum1_band_vbuc1
lda #{c1}
and {m1}
tay
//FRAGMENT vbuyy=vbuxx_band_vbuc1
txa
and #{c1}
tay
//FRAGMENT vbuaa=vbuaa_band_vbuc1
and #{c1}
//FRAGMENT vbuaa=vbuyy_band_vbuc1
tya
and #{c1}
//FRAGMENT vbuyy=vbuaa_band_vbuc1
and #{c1}
tay
//FRAGMENT vbuyy=vbuyy_band_vbuc1
tya
and #{c1}
tay
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1
ldy {m1}
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1
ldy {m1}
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1
ldx {m1}
ldy {c1},x
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx
lda {c1},x
sta {m1}
//FRAGMENT vbuaa=vbuc1_minus_vbum1
lda #{c1}
sec
sbc {m1}
//FRAGMENT vbuxx=vbuc1_minus_vbum1
lda #{c1}
sec
sbc {m1}
tax
//FRAGMENT vbuyy=vbuc1_minus_vbum1
lda #{c1}
sec
sbc {m1}
tay
//FRAGMENT vbum1=vbuc1_minus_vbuxx
txa
eor #$ff
sec
adc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_minus_vbuxx
txa
eor #$ff
sec
adc #{c1}
//FRAGMENT vbuxx=vbuc1_minus_vbuxx
txa
eor #$ff
sec
adc #{c1}
tax
//FRAGMENT vbuyy=vbuc1_minus_vbuxx
txa
eor #$ff
sec
adc #{c1}
tay
//FRAGMENT vbum1=vbuc1_minus_vbuyy
tya
eor #$ff
sec
adc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_minus_vbuyy
tya
eor #$ff
sec
adc #{c1}
//FRAGMENT vbuxx=vbuc1_minus_vbuyy
tya
eor #$ff
sec
adc #{c1}
tax
//FRAGMENT vbuyy=vbuc1_minus_vbuyy
tya
eor #$ff
sec
adc #{c1}
tay
//FRAGMENT vbuaa=vbum1_ror_vbum2
lda {m1}
ldy {m2}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbum1_ror_vbum2
lda {m1}
ldx {m2}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbum1_ror_vbum2
lda {m1}
ldy {m2}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbum2_ror_vbuaa
tay
lda {m2}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbum1_ror_vbuaa
tay
lda {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbum1_ror_vbuaa
tax
lda {m1}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbum1_ror_vbuaa
tay
lda {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbum2_ror_vbuxx
lda {m2}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbum1_ror_vbuxx
lda {m1}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
//FRAGMENT vbuxx=vbum1_ror_vbuxx
lda {m1}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbum1_ror_vbuxx
lda {m1}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tay
//FRAGMENT vbum1=vbum2_ror_vbuyy
lda {m2}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbum1_ror_vbuyy
lda {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbum1_ror_vbuyy
lda {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tax
//FRAGMENT vbuyy=vbum1_ror_vbuyy
lda {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbuxx_ror_vbum2
ldy {m2}
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_vbum1
ldy {m1}
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuxx_ror_vbum1
txa
ldx {m1}
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuxx_ror_vbum1
ldy {m1}
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbuxx_ror_vbuaa
tay
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_vbuaa
tay
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuxx_ror_vbuaa
tay
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuxx_ror_vbuaa
tay
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbuxx_ror_vbuxx
txa
tay
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_vbuxx
txa
tay
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuxx_ror_vbuxx
txa
tax
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuxx_ror_vbuxx
txa
tay
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbuxx_ror_vbuyy
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_vbuyy
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuxx_ror_vbuyy
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuxx_ror_vbuyy
txa
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbuyy_ror_vbum2
tya
ldy {m2}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_vbum1
tya
ldy {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuyy_ror_vbum1
ldx {m1}
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuyy_ror_vbum1
tya
ldy {m1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT vbum1=vbuyy_ror_vbuaa
tax
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_vbuaa
tax
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
//FRAGMENT vbuxx=vbuyy_ror_vbuaa
tax
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuyy_ror_vbuaa
tax
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tay
//FRAGMENT vbum1=vbuyy_ror_vbuxx
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_vbuxx
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
//FRAGMENT vbuxx=vbuyy_ror_vbuxx
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuyy_ror_vbuxx
tya
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tay
//FRAGMENT vbum1=vbuyy_ror_vbuyy
tya
tay
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_vbuyy
tya
tay
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuyy_ror_vbuyy
tya
tax
cpx #0
beq !e+
!:
lsr
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuyy_ror_vbuyy
tya
tay
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
tay
//FRAGMENT pbsc1_derefidx_vbuxx_eq_vbsc2_then_la1
lda {c1},x
cmp #{c2}
beq {la1}
//FRAGMENT pbsc1_derefidx_vbuyy_eq_vbsc2_then_la1
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT vbuxx=_neg_vbuxx
dex
txa
eor #$ff
tax
//FRAGMENT vbuyy=_neg_vbuyy
dey
tya
eor #$ff
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx
lda {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy
lda {c1},y
//FRAGMENT vbuxx_ge_vbuc1_then_la1
cpx #{c1}
bcs {la1}
//FRAGMENT vwum1=vwuc1_minus_vbuxx
stx $ff
lda #<{c1}
sec
sbc $ff
sta {m1}
lda #>{c1}
sbc #00
sta {m1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_plus_vbsxx
ldy #{c1}
lda ({z2}),y
stx $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1_plus_vbsm2
ldy #{c1}
lda ({z1}),y
clc
adc {m2}
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1_plus_vbsxx
ldy #{c1}
lda ({z1}),y
stx $ff
clc
adc $ff
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1_plus_vbsm2
ldy #{c1}
lda ({z1}),y
clc
adc {m2}
tax
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1_plus_vbsxx
ldy #{c1}
lda ({z1}),y
stx $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1_plus_vbsm2
ldy #{c1}
lda ({z1}),y
clc
adc {m2}
tay
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1_plus_vbsxx
ldy #{c1}
lda ({z1}),y
stx $ff
clc
adc $ff
tay
//FRAGMENT pwuc1_derefidx_vbuaa=vwuc2
tay
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=vwuc2
lda #<{c2}
sta {c1},x
lda #>{c2}
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=vwuc2
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbuxx=_byte_vwum1
lda {m1}
sta {c1},x
//FRAGMENT vbum1=vbuxx_rol_2
txa
asl
asl
sta {m1}
//FRAGMENT vbuxx=vbum1_rol_2
lda {m1}
asl
asl
tax
//FRAGMENT vbuxx=vbuxx_rol_2
txa
asl
asl
tax
//FRAGMENT pduc1_derefidx_vbuxx=vdum1
lda {m1}
sta {c1},x
lda {m1}+1
sta {c1}+1,x
lda {m1}+2
sta {c1}+2,x
lda {m1}+3
sta {c1}+3,x
//FRAGMENT pwuc1_derefidx_vbuaa=vbuc2
tay
lda #{c2}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=vbuc2
lda #{c2}
sta {c1},x
lda #0
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=vbuc2
lda #{c2}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT 0_neq_vbuxx_then_la1
cpx #0
bne {la1}
//FRAGMENT vbuaa=vbum1_bor_vbuyy
tya
ora {m1}
//FRAGMENT vbuxx=vbum1_bor_vbuyy
tya
ora {m1}
tax
//FRAGMENT vbuyy=vbum1_bor_vbuyy
tya
ora {m1}
tay
//FRAGMENT vbum1=vbuaa_bor_vbuaa
sta {m1}
//FRAGMENT vbuaa_lt_vwum1_then_la1
ldy {m1}+1
bne {la1}
cmp {m1}
bcc {la1}
//FRAGMENT vwum1=vwum2_plus_pwuc1_derefidx_vbuaa
tay
clc
lda {m2}
adc {c1},y
sta {m1}
lda {m2}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_pwuc1_derefidx_vbuxx
clc
lda {m2}
adc {c1},x
sta {m1}
lda {m2}+1
adc {c1}+1,x
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_pwuc1_derefidx_vbuyy
clc
lda {m2}
adc {c1},y
sta {m1}
lda {m2}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT vbuaa=pbuc1_derefidx_(_deref_pbuc2)_rol_1
ldy {c2}
lda {c1},y
asl
//FRAGMENT vbuxx=pbuc1_derefidx_(_deref_pbuc2)_rol_1
ldx {c2}
lda {c1},x
asl
tax
//FRAGMENT vbuyy=pbuc1_derefidx_(_deref_pbuc2)_rol_1
ldy {c2}
lda {c1},y
asl
tay
//FRAGMENT vwum1=vwum2_plus_vbuaa
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_vbuxx
txa
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_vbuyy
tya
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vbuaa=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_(_deref_pbuc2)
ldx {c2}
ldy {c1},x
//FRAGMENT vbuaa_eq_0_then_la1
cmp #0
beq {la1}
//FRAGMENT _deref_pbuz1=pbuc1_derefidx_vbuaa
tay
lda {c1},y
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=pbuc1_derefidx_vbuxx
lda {c1},x
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=pbuc1_derefidx_vbuyy
lda {c1},y
ldy #0
sta ({z1}),y
//FRAGMENT vbum1=pbuc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuaa
tay
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuaa
tay
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_vbuaa
tax
ldy {c1},x
//FRAGMENT vbuaa_ge_vbum1_then_la1
cmp {m1}
bcs {la1}
//FRAGMENT vbsaa=_sbyte_vwum1
lda {m1}
//FRAGMENT vbsxx=_sbyte_vwum1
ldx {m1}
//FRAGMENT vbsm1=vbsm2_minus_vbsxx
txa
eor #$ff
sec
adc {m2}
sta {m1}
//FRAGMENT vbsm1=vbsm2_minus_vbsyy
tya
eor #$ff
sec
adc {m2}
sta {m1}
//FRAGMENT vbsm1=vbsxx_minus_vbsm2
txa
sec
sbc {m2}
sta {m1}
//FRAGMENT vbsm1=vbsxx_minus_vbsxx
lda #0
sta {m1}
//FRAGMENT vbsm1=vbsxx_minus_vbsyy
txa
sty $ff
sec
sbc $ff
sta {m1}
//FRAGMENT vbsm1=vbsyy_minus_vbsm2
tya
sec
sbc {m2}
sta {m1}
//FRAGMENT vbsm1=vbsyy_minus_vbsxx
tya
stx $ff
sec
sbc $ff
sta {m1}
//FRAGMENT vbsm1=vbsyy_minus_vbsyy
lda #0
sta {m1}
//FRAGMENT vbuaa=_byte_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte_vwum1
lda {m1}
tax
//FRAGMENT vbuyy=_byte_vwum1
lda {m1}
tay
//FRAGMENT vbuaa=vwum1_band_vbuc1
lda #{c1}
and {m1}
//FRAGMENT vbuxx=vwum1_band_vbuc1
lda #{c1}
and {m1}
tax
//FRAGMENT vbuyy=vwum1_band_vbuc1
lda #{c1}
and {m1}
tay
//FRAGMENT vbuaa_neq_0_then_la1
cmp #0
bne {la1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_rol_4
ldy {m1}
lda {c1},y
asl
asl
asl
asl
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_rol_4
ldx {m1}
lda {c1},x
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_rol_4
ldy {m1}
lda {c1},y
asl
asl
asl
asl
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_rol_4
lda {c1},x
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_rol_4
lda {c1},x
asl
asl
asl
asl
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_rol_4
lda {c1},x
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_rol_4
lda {c1},x
asl
asl
asl
asl
tay
//FRAGMENT vbuaa=vbum1_bor_pbuc1_derefidx_vbum2
lda {m1}
ldy {m2}
ora {c1},y
//FRAGMENT vbuxx=vbum1_bor_pbuc1_derefidx_vbum2
lda {m1}
ldx {m2}
ora {c1},x
tax
//FRAGMENT vbuyy=vbum1_bor_pbuc1_derefidx_vbum2
lda {m1}
ldy {m2}
ora {c1},y
tay
//FRAGMENT vbum1=vbuaa_bor_pbuc1_derefidx_vbum2
ldy {m2}
ora {c1},y
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_pbuc1_derefidx_vbum1
ldy {m1}
ora {c1},y
//FRAGMENT vbuxx=vbuaa_bor_pbuc1_derefidx_vbum1
ldx {m1}
ora {c1},x
tax
//FRAGMENT vbuyy=vbuaa_bor_pbuc1_derefidx_vbum1
ldy {m1}
ora {c1},y
tay
//FRAGMENT vbum1=vbuxx_bor_pbuc1_derefidx_vbum2
ldy {m2}
txa
ora {c1},y
sta {m1}
//FRAGMENT vbuaa=vbuxx_bor_pbuc1_derefidx_vbum1
ldy {m1}
txa
ora {c1},y
//FRAGMENT vbuxx=vbuxx_bor_pbuc1_derefidx_vbum1
txa
ldx {m1}
ora {c1},x
tax
//FRAGMENT vbuyy=vbuxx_bor_pbuc1_derefidx_vbum1
ldy {m1}
txa
ora {c1},y
tay
//FRAGMENT vbum1=vbuyy_bor_pbuc1_derefidx_vbum2
tya
ldy {m2}
ora {c1},y
sta {m1}
//FRAGMENT vbuaa=vbuyy_bor_pbuc1_derefidx_vbum1
tya
ldy {m1}
ora {c1},y
//FRAGMENT vbuxx=vbuyy_bor_pbuc1_derefidx_vbum1
ldx {m1}
tya
ora {c1},x
tax
//FRAGMENT vbuyy=vbuyy_bor_pbuc1_derefidx_vbum1
tya
ldy {m1}
ora {c1},y
tay
//FRAGMENT vbum1=vbum2_bor_pbuc1_derefidx_vbuxx
lda {c1},x
ora {m2}
sta {m1}
//FRAGMENT vbuaa=vbum1_bor_pbuc1_derefidx_vbuxx
lda {c1},x
ora {m1}
//FRAGMENT vbuxx=vbum1_bor_pbuc1_derefidx_vbuxx
lda {c1},x
ora {m1}
tax
//FRAGMENT vbuyy=vbum1_bor_pbuc1_derefidx_vbuxx
lda {c1},x
ora {m1}
tay
//FRAGMENT vbum1=vbuaa_bor_pbuc1_derefidx_vbuxx
ora {c1},x
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_pbuc1_derefidx_vbuxx
ora {c1},x
//FRAGMENT vbuxx=vbuaa_bor_pbuc1_derefidx_vbuxx
ora {c1},x
tax
//FRAGMENT vbuyy=vbuaa_bor_pbuc1_derefidx_vbuxx
ora {c1},x
tay
//FRAGMENT vbum1=vbuxx_bor_pbuc1_derefidx_vbuxx
txa
ora {c1},x
sta {m1}
//FRAGMENT vbuaa=vbuxx_bor_pbuc1_derefidx_vbuxx
txa
ora {c1},x
//FRAGMENT vbuxx=vbuxx_bor_pbuc1_derefidx_vbuxx
txa
ora {c1},x
tax
//FRAGMENT vbuyy=vbuxx_bor_pbuc1_derefidx_vbuxx
txa
ora {c1},x
tay
//FRAGMENT vbum1=vbuyy_bor_pbuc1_derefidx_vbuxx
tya
ora {c1},x
sta {m1}
//FRAGMENT vbuaa=vbuyy_bor_pbuc1_derefidx_vbuxx
tya
ora {c1},x
//FRAGMENT vbuxx=vbuyy_bor_pbuc1_derefidx_vbuxx
tya
ora {c1},x
tax
//FRAGMENT vbuyy=vbuyy_bor_pbuc1_derefidx_vbuxx
tya
ora {c1},x
tay
//FRAGMENT 0_neq_pbuc1_derefidx_vbuaa_then_la1
tay
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT 0_neq_pbuc1_derefidx_vbuxx_then_la1
lda {c1},x
cmp #0
bne {la1}
//FRAGMENT 0_neq_pbuc1_derefidx_vbuyy_then_la1
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT _deref_pbuz1=vbuaa
ldy #0
sta ({z1}),y
//FRAGMENT vbuxx=_deref_pbuc1_minus_1
ldx {c1}
dex
//FRAGMENT vbuaa_le_vbuc1_then_la1
cmp #{c1}
bcc {la1}
beq {la1}
//FRAGMENT vbuaa=vbuaa_plus_vbuc1
clc
adc #{c1}
//FRAGMENT vbuxx=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
tax
//FRAGMENT vbuyy=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
tay
//FRAGMENT vbum1_le_vbuxx_then_la1
cpx {m1}
bcs {la1}
//FRAGMENT vbuaa=vbum1_minus_1
lda {m1}
sec
sbc #1
//FRAGMENT vwum1=vbuaa_rol__deref_pbuc1
ldy {c1}
sta {m1}
lda #0
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vbuxx_rol__deref_pbuc1
ldy {c1}
txa
sta {m1}
lda #0
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vbuyy_rol__deref_pbuc1
tya
ldy {c1}
sta {m1}
lda #0
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbuaa=_lo_pbuz1
lda {z1}
//FRAGMENT vbuxx=_lo_pbuz1
ldx {z1}
//FRAGMENT vbuaa=_hi_pbuz1
lda {z1}+1
//FRAGMENT vbuxx=_hi_pbuz1
ldx {z1}+1
//FRAGMENT vbuxx_lt__deref_pbuc1_then_la1
cpx {c1}
bcc {la1}
//FRAGMENT vbuxx_lt_vbuc1_then_la1
cpx #{c1}
bcc {la1}
//FRAGMENT vbsm1=vbsxx
stx {m1}
//FRAGMENT vbuxx_le__deref_pbuc1_then_la1
lda {c1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuxx_lt_vwum1_then_la1
lda {m1}+1
bne {la1}
cpx {m1}
bcc {la1}
//FRAGMENT vbuyy_lt_vwum1_then_la1
lda {m1}+1
bne {la1}
cpy {m1}
bcc {la1}
//FRAGMENT vbuxx_ge_vbum1_then_la1
cpx {m1}
bcs {la1}
//FRAGMENT vbuxx_neq_0_then_la1
cpx #0
bne {la1}
//FRAGMENT vbuyy=_byte0_vwum1
ldy {m1}
//FRAGMENT _deref_pbuc1=vbuyy
sty {c1}
//FRAGMENT vbuyy=_byte1_vwum1
ldy {m1}+1
//FRAGMENT vbuyy=_lo_pbuz1
ldy {z1}
//FRAGMENT vbuyy=_hi_pbuz1
ldy {z1}+1
//FRAGMENT vbuxx=vbuc1
ldx #{c1}
//FRAGMENT vbuxx_le_vbum1_then_la1
lda {m1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbum1=vbuxx_minus_1
dex
stx {m1}
//FRAGMENT vbuxx=_inc_vbuxx
inx
//FRAGMENT vbuaa=vbuxx_minus_1
txa
sec
sbc #1
//FRAGMENT vbuxx=vbum1_minus_1
ldx {m1}
dex
//FRAGMENT vbuyy=vbum1_minus_1
lda {m1}
tay
dey
//FRAGMENT vbuyy=vbuxx_minus_1
txa
tay
dey
//FRAGMENT vbum1=vbuyy
sty {m1}
//FRAGMENT 0_neq_vbuyy_then_la1
cpy #0
bne {la1}
//FRAGMENT vbuyy=vbuc1
ldy #{c1}
//FRAGMENT vbuyy=_inc_vbuyy
iny
//FRAGMENT vbum1_ge_vbuxx_then_la1
lda {m1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuyy=vbum1
ldy {m1}
//FRAGMENT vbum1_ge_vbuyy_then_la1
lda {m1}
sty $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuxx_ge_vbuyy_then_la1
sty $ff
cpx $ff
bcs  {la1}
//FRAGMENT vbuaa=vbuxx
txa
//FRAGMENT vbuyy=vbuxx
txa
tay
//FRAGMENT vbuyy=_lo_vwum1
ldy {m1}
//FRAGMENT vbuxx_le_vbuc1_then_la1
cpx #{c1}
bcc {la1}
beq {la1}
//FRAGMENT vbuyy_lt_vbuc1_then_la1
cpy #{c1}
bcc {la1}
//FRAGMENT vbuyy_le_vbuc1_then_la1
cpy #{c1}
bcc {la1}
beq {la1}
//FRAGMENT vbuaa=vbuyy
tya
//FRAGMENT vbuxx=vbuaa
tax
//FRAGMENT vbuxx=vbuyy
tya
tax
//FRAGMENT vbuyy=vbuaa
tay
//FRAGMENT vbuyy=_hi_vwum1
ldy {m1}+1
//FRAGMENT vbuyy_eq_0_then_la1
cpy #0
beq {la1}
//FRAGMENT vbuyy_neq_vbuc1_then_la1
cpy #{c1}
bne {la1}
//FRAGMENT vbuyy_ge_vbum1_then_la1
cpy {m1}
bcs {la1}
//FRAGMENT vbuaa=vbuc1
lda #{c1}
//FRAGMENT 0_eq_vbuyy_then_la1
cpy #0
beq {la1}
//FRAGMENT vbuyy_eq_vbuc1_then_la1
cpy #{c1}
beq {la1}
//FRAGMENT vbuxx=vbuxx_ror_1
txa
lsr
tax
//FRAGMENT vbuyy_neq_0_then_la1
cpy #0
bne {la1}
//FRAGMENT vbuyy=vbuyy_ror_1
tya
lsr
tay
//FRAGMENT vbsxx=_inc_vbsxx
inx
//FRAGMENT vbsyy=_sbyte_vwum1
ldy {m1}
//FRAGMENT vbsyy=_inc_vbsyy
iny
//FRAGMENT vbuyy=_deref_pbuc1
ldy {c1}
//FRAGMENT pbuc1_derefidx_vbuxx=vbuaa
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuaa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbuxx
ldy {m1}
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuxx
tay
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=vbuxx
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbuyy
tya
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuyy
tax
tya
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=vbuyy
tya
sta {c1},x
//FRAGMENT vbuyy=_lo_vwsm1
ldy {m1}
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx
lda {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx
ldy {c1},x
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy
lda {c1},y
tay
//FRAGMENT vbsm1=vbsyy
sty {m1}
//FRAGMENT vbsyy_lt_0_then_la1
cpy #0
bmi {la1}
//FRAGMENT vbsxx=vbsc1
ldx #{c1}
//FRAGMENT vbuaa=vbuaa_bor_vbuyy
sty $ff
ora $ff
//FRAGMENT vbuyy=_hi_vwsm1
ldy {m1}+1
//FRAGMENT vbuxx_ge_vbuaa_then_la1
tay
sty $ff
cpx $ff
bcs  {la1}
//FRAGMENT vbsaa=vbsxx
txa
//FRAGMENT vbsyy=vbsxx
txa
tay
//FRAGMENT vbuaa=vbuaa_bor_vbuxx
stx $ff
ora $ff
//FRAGMENT vbum1=vbum1_bor_vbuaa
ora {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_pwuc1_derefidx_vbuaa
tay
clc
lda {m1}
adc {c1},y
sta {m1}
lda {m1}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=vwum1_plus_vbuaa
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT _deref_pssc1=_memset_vbuc2
ldy #{c2}
lda #0
!:
dey
sta {c1},y
bne !-
//FRAGMENT _deref_pwsc1=vwsc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT _deref_qssc1=pssc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT _deref_pwsc1=vbsc2
NO_SYNTHESIS
//FRAGMENT _deref_pwsc1=vwuc2
NO_SYNTHESIS
//FRAGMENT pbuz1=pbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT _deref_pbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbsc1=vbsc2
lda #{c2}
sta {c1}
//FRAGMENT _deref_pbsc1=_deref_pbsc2
lda {c2}
sta {c1}
//FRAGMENT _deref_pbuc1_le_0_then_la1
lda {c1}
cmp #0
beq {la1}
//FRAGMENT _deref_pbuc1=_dec__deref_pbuc1
dec {c1}
//FRAGMENT 0_neq__deref_pbuc1_then_la1
lda {c1}
cmp #0
bne {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_minus_1
ldx {c1}
dex
stx {c1}
//FRAGMENT _deref_pbuc1_ge_vbuc2_then_la1
lda {c1}
cmp #{c2}
bcs {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_plus_1
lda {c1}
inc
sta {c1}
//FRAGMENT vwsm1=_deref_pwsc1_plus_vbsc2
NO_SYNTHESIS
//FRAGMENT vwsm1=_deref_pwsc1_plus_vwuc2
NO_SYNTHESIS
//FRAGMENT vwsm1=_deref_pwsc1_plus_vwsc2
clc
lda {c1}
adc #<{c2}
sta {m1}
lda {c1}+1
adc #>{c2}
sta {m1}+1
//FRAGMENT _deref_pwsc1=vwsm1
lda {m1}
sta {c1}
lda {m1}+1
sta {c1}+1
//FRAGMENT vbum1=_deref_pbuc1_bxor_vbuc2
lda #{c2}
eor {c1}
sta {m1}
