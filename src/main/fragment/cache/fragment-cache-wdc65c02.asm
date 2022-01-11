//KICKC FRAGMENT CACHE 1741e426fe 1741e44ddc
//FRAGMENT vwsz1=vwsc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT isr_rom_sys_cx16_entry

//FRAGMENT _deref_pbuc1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {c1}
//FRAGMENT _deref_pbuc1=vbuc2
lda #{c2}
sta {c1}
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
//FRAGMENT vbum1=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
sta {m1}
//FRAGMENT vwum1=_deref_pwuc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT vbum1=_deref_pbuc1_rol_1
lda {c1}
asl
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
//FRAGMENT vbum1_eq_vbuc1_then_la1
lda #{c1}
cmp {m1}
beq {la1}
//FRAGMENT vbum1=_byte0_vwum2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwum2
lda {m2}+1
sta {m1}
//FRAGMENT vbum1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {m1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=_inc_pbuc1_derefidx_(_deref_pbuc2)
ldx {c2}
lda {c1},x
inc
ldx {c2}
sta {c1},x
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
//FRAGMENT pprz1=pprc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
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
//FRAGMENT vbum1=_inc_vbum1
inc {m1}
//FRAGMENT 0_eq__deref_pbuc1_then_la1
lda {c1}
beq {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_minus_vbuc2
lda {c1}
sec
sbc #{c2}
sta {c1}
//FRAGMENT 0_eq_vwum1_then_la1
lda {m1}
ora {m1}+1
beq {la1}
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
//FRAGMENT vwsm1=pwsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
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
lda {m2}
clc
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
//FRAGMENT pssz1=pssz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT 0_neq__deref_pwuc1_then_la1
lda {c1}
ora {c1}+1
bne {la1}
//FRAGMENT vbsm1=pbsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT 0_neq_pwuz1_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y
bne {la1}
iny
lda ({z1}),y
bne {la1}
//FRAGMENT pbuz1_derefidx_vbuc1_eq_0_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
beq {la1}
//FRAGMENT pbuz1_derefidx_vbuc1_eq_vbuc2_then_la1
lda #{c2}
ldy #{c1}
cmp ({z1}),y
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
sta $ff
clc
adc {m1}
sta {m1}
lda $ff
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
lda {m1}
sec
sbc $fe
sta {m1}
lda {m1}+1
sbc $ff
sta {m1}+1
//FRAGMENT vbsm1=vbsm2_band_vbsc1
lda #{c1}
and {m2}
sta {m1}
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
//FRAGMENT vwum1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1_neq__deref_pwuc1_then_la1
lda {m1}+1
cmp {c1}+1
bne {la1}
lda {m1}
cmp {c1}
bne {la1}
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
//FRAGMENT vbsm1=vbsm2
lda {m2}
sta {m1}
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_plus_vbum2
lda {m2}
ldy #{c1}
clc
adc ({z1}),y
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_band_vbuc2
ldy #{c1}
lda ({z1}),y
and #{c2}
sta ({z1}),y
//FRAGMENT vbsm1=vbsc1
lda #{c1}
sta {m1}
//FRAGMENT vwum1=vbuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT pwsz1_derefidx_vbuc1=pwsz1_derefidx_vbuc1_plus_vbsm2
ldy #{c1}
lda {m2}
sta $ff
clc
adc ({z1}),y
sta ({z1}),y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc ({z1}),y
sta ({z1}),y
//FRAGMENT pwsz1_derefidx_vbuc1_gt_vbsc2_then_la1
ldy #{c1}
lda {z1}
sta $fe
lda {z1}+1
sta $ff
lda #<{c2}
cmp ($fe),y
iny
lda #>{c2}
sbc ($fe),y
bvc !+
eor #$80
!:
bmi {la1}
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
//FRAGMENT pssz1=qssz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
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
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
ldy {c1}
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT pwuc1_derefidx_vbum1=vwum2
ldy {m1}
lda {m2}
sta {c1},y
lda {m2}+1
sta {c1}+1,y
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
//FRAGMENT vbum1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
//FRAGMENT vwum1=vwum2_plus__deref_pwuc1
lda {m2}
clc
adc {c1}
sta {m1}
lda {m2}+1
adc {c1}+1
sta {m1}+1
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
//FRAGMENT vbum1=vbum2_plus_vbum3
lda {m2}
clc
adc {m3}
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
//FRAGMENT pwuz1_derefidx_vbuc1=vwum2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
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
lda {z2}
clc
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
//FRAGMENT _stackpushbyte_=vbum1
lda {m1}
pha
//FRAGMENT call__deref_pprz1
jsr {la1}
{la1}: @outside_flow
jmp ({z1})  @outside_flow
//FRAGMENT _stackpullpadding_1
pla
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
//FRAGMENT vbum1_lt_vbum2_then_la1
lda {m1}
cmp {m2}
bcc {la1}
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
//FRAGMENT vwum1=vwum2_rol_vbuc1
ldy #{c1}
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
//FRAGMENT vwum1=vwum2_bor_vwum3
lda {m2}
ora {m3}
sta {m1}
lda {m2}+1
ora {m3}+1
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
sec
lda {z2}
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
//FRAGMENT vwum1=vwum2_plus_vwuc1
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT pvoz1=pvoz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT pwuz1=pwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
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
lda {m1}
clc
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
//FRAGMENT pbuz1_derefidx_vbuc1=vbum2
lda {m2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT qssz1_derefidx_vbuc1=pssc2
ldy #{c1}
lda #<{c2}
sta ({z1}),y
iny
lda #>{c2}
sta ({z1}),y
//FRAGMENT vbum1=vbum2_band_vbuc1
lda #{c1}
and {m2}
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
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_band_vbuc2
lda #{c2}
ldy #{c1}
and ({z2}),y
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
//FRAGMENT vwum1=vwum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vbum1=vbum2_bor_vbum3
lda {m2}
ora {m3}
sta {m1}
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
//FRAGMENT vbum1=_byte0_vwsm2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwsm2
lda {m2}+1
sta {m1}
//FRAGMENT vwum1_eq_vbuc1_then_la1
lda {m1}+1
bne !+
lda {m1}
cmp #{c1}
beq {la1}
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
//FRAGMENT vwum1=_word0_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vbum1=_byte2_vdum2
lda {m2}+2
sta {m1}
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
//FRAGMENT vbum1=_byte1_vdum2
lda {m2}+1
sta {m1}
//FRAGMENT vbum1_neq_vbuc1_then_la1
lda #{c1}
cmp {m1}
bne {la1}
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
lda {m1}
adc {c1}
sta {m1}
lda {m1}+1
adc {c1}+1
sta {m1}+1
//FRAGMENT pwuz1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
lda #0
iny
sta ({z1}),y
//FRAGMENT _deref_pwuz1=vwum2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT vbum1=_byte_vwum2
lda {m2}
sta {m1}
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
//FRAGMENT pssz1=_deref_qssc1
lda {c1}
sta {z1}
lda {c1}+1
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
//FRAGMENT _deref_pwuz1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta ({z1}),y
iny
lda ({z2}),y
sta ({z1}),y
//FRAGMENT vbum1=vbum2_minus_vbum3
lda {m2}
sec
sbc {m3}
sta {m1}
//FRAGMENT vbum1=_deref_pbuz2_rol_1
ldy #0
lda ({z2}),y
asl
sta {m1}
//FRAGMENT vwum1=vwuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=_dec_vbum1
dec {m1}
//FRAGMENT _deref_pbuz1_eq_vbum2_then_la1
lda {m2}
ldy #0
cmp ({z1}),y
beq {la1}
//FRAGMENT _deref_pbuz1=_inc__deref_pbuz1
ldy #0
lda ({z1}),y
inc
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pwuz1=vbuc1
lda #{c1}
ldy #0
sta ({z1}),y
tya
iny
sta ({z1}),y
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
//FRAGMENT vbum1_eq_0_then_la1
lda {m1}
beq {la1}
//FRAGMENT vdum1=vdum1_plus_vdum2
clc
lda {m1}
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
clc
lda {m1}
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
lda {m2}
clc
adc {c1}
sta {m1}
lda {m2}+1
adc {c1}+1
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
//FRAGMENT vbum1=_byte0_pbuz2
lda {z2}
sta {m1}
//FRAGMENT vbum1=_byte1_pbuz2
lda {z2}+1
sta {m1}
//FRAGMENT vwum1_lt__deref_pbuc1_then_la1
lda {m1}+1
bne !+
lda {m1}
cmp {c1}
bcc {la1}
!:
//FRAGMENT vwum1_ge_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bne !+
lda {m2}
cmp {m1}
beq {la1}
!:
bcc {la1}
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
//FRAGMENT 0_neq__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
cmp #0
bne {la1}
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
//FRAGMENT vwum1=vwum1_bor_vbuc1
lda #{c1}
ora {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_minus_vwum2
lda {m1}
sec
sbc {m2}
sta {m1}
lda {m1}+1
sbc {m2}+1
sta {m1}+1
//FRAGMENT vwum1_le_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bne !+
lda {m1}
cmp {m2}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwum1_eq_vwum2_then_la1
lda {m1}
cmp {m2}
bne !+
lda {m1}+1
cmp {m2}+1
beq {la1}
!:
//FRAGMENT _deref_pwuc1=_dec__deref_pwuc1
lda {c1}
bne !+
dec {c1}+1
!:
dec {c1}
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
ldy #0
lda ({z2}),y
cmp {m1}
bne {la1}
iny
lda ({z2}),y
cmp {m1}+1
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
//FRAGMENT vbsm1=_neg_vbsm1
lda {m1}
eor #$ff
clc
adc #$01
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
//FRAGMENT pbuz1=pbuz1_plus_vwuc1
lda {z1}
clc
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
//FRAGMENT vbum1=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT pbuz1=pbuz1_minus_vwuc1
lda {z1}
sec
sbc #<{c1}
sta {z1}
lda {z1}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=vbum1_band_vbuc1
lda #{c1}
and {m1}
sta {m1}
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
ldy #{c1}
lda ({z2}),y
clc
adc {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT pwuz1=pwuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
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
//FRAGMENT vwum1=vwuc1_plus_vwum1
lda {m1}
clc
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum1_bor_vwum2
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_plus_pwuc1_derefidx_vbum2
ldy {m2}
clc
lda {m1}
adc {c1},y
sta {m1}
lda {m1}+1
adc {c1}+1,y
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
//FRAGMENT vwum1=vwum1_rol_3
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum1_ror_5
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum1_rol_vbuc1
ldy #{c1}
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwuz2_plus_vwum1
clc
lda {m1}
adc {z2}
sta {m1}
lda {m1}+1
adc {z2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_plus_vwuc1
lda {m1}
clc
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum1_minus_vbuc1
sec
lda {m1}
sbc #{c1}
sta {m1}
lda {m1}+1
sbc #0
sta {m1}+1
//FRAGMENT vbum1=vbum2_bor_vbum1
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_bor_vbum2
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vwum1=_deref_pwuc1_plus_vwum1
clc
lda {m1}
adc {c1}
sta {m1}
lda {m1}+1
adc {c1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_ror_3
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum1_plus_vbum2
lda {m2}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vwum1=vwum2_plus_vwum1
clc
lda {m1}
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
//FRAGMENT vbum1_neq_vbum2_then_la1
lda {m1}
cmp {m2}
bne {la1}
//FRAGMENT vwum1_ge_vbuc1_then_la1
lda {m1}+1
bne {la1}
lda {m1}
cmp #{c1}
bcs {la1}
!:
//FRAGMENT vwum1=vwum2_rol_2
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum2_rol_6
lda {m2}+1
lsr
sta $ff
lda {m2}
ror
sta {m1}+1
lda #0
ror
sta {m1}
lsr $ff
ror {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum2_rol_1
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
//FRAGMENT vdum1=vdum2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
lda {m2}+2
adc #0
sta {m1}+2
lda {m2}+3
adc #0
sta {m1}+3
//FRAGMENT vwum1=_dec_vwum1
lda {m1}
bne !+
dec {m1}+1
!:
dec {m1}
//FRAGMENT _deref_(_deref_qbuc1)=vbum1
lda {m1}
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2
lda {c1}
ora {c2}
sta {c1}
//FRAGMENT vbum1=_byte0_vdum2
lda {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {m1}
//FRAGMENT vwum1=_word_pbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbum1=vbuc1_plus_vbum2
lda #{c1}
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1_gt_0_then_la1
lda {m1}
bne {la1}
//FRAGMENT vbum1_lt__deref_pbuz2_then_la1
ldy #0
lda ({z2}),y
cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT pbuz1_derefidx_vbum2=vbuc1
lda #{c1}
ldy {m2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vbum3
lda {m3}
ldy {m2}
sta ({z1}),y
//FRAGMENT pbuz1=pbuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=(qbuz2_derefidx_vbuc1)_derefidx_vbum3
ldy #{c1}
lda ({z2}),y
sta $fe
iny
lda ({z2}),y
sta $ff
ldy {m3}
lda ($fe),y
sta {m1}
//FRAGMENT vbum1=vbum2_plus_1
lda {m2}
inc
sta {m1}
//FRAGMENT vbum1=pbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1_lt_pbuz2_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z2}),y

cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT pssz1=pssc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT _deref_(_deref_qbuc1)=vbuc2
lda #{c2}
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT vwum1=vwuz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT vwum1=vwuz2_minus_vwuc1
sec
lda {z2}
sbc #<{c1}
sta {m1}
lda {z2}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum2_ror_4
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
//FRAGMENT call_vprc1
jsr {c1}
//FRAGMENT vbum1=vbum2_rol_vbuc1
lda {m2}
ldy #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT vwum1=vwuc1_rol_vbum2
ldy {m2}
lda #<{c1}
sta {m1}
lda #>{c1}+1
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwum2_rol_vbum3
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
ldy {m3}
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vdum1=vdum2_plus_vbum3
lda {m3}
clc
adc {m2}
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
lda {m2}+2
adc #0
sta {m1}+2
lda {m2}+3
adc #0
sta {m1}+3
//FRAGMENT vbum1=vbum1_plus_2
lda {m1}
clc
adc #2
sta {m1}
//FRAGMENT vdum1=vdum1_plus_vwum2
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
lda {m1}+2
adc #0
sta {m1}+2
lda {m1}+3
adc #0
sta {m1}+3
//FRAGMENT pssz1=_deref_qssz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_rol_4
ldy #{c1}
lda ({z2}),y
asl
asl
asl
asl
sta {m1}
//FRAGMENT qssz1=qssz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT pssz1=qssz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vwum1=vwum2_rol_7
lda {m2}+1
lsr
lda {m2}
ror
sta {m1}+1
lda #0
ror
sta {m1}
//FRAGMENT vwum1=vwum2_bxor_vwum3
lda {m2}
eor {m3}
sta {m1}
lda {m2}+1
eor {m3}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_ror_9
lda {m2}+1
lsr
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol_8
lda {m2}
sta {m1}+1
lda #0
sta {m1}
//FRAGMENT _deref_pwuc1=vwuc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT _deref_pwuc1=_deref_pwuc2
lda {c2}
sta {c1}
lda {c2}+1
sta {c1}+1
//FRAGMENT vwum1=_word_pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vdum1=pduc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
lda {c1}+2,y
sta {m1}+2
lda {c1}+3,y
sta {m1}+3
//FRAGMENT vbsm1=vbsm2_minus_vbsm1
lda {m2}
sec
sbc {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_rol_vbuc1
lda {m1}
ldy #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT vdum1=vdum1_plus_vbum2
lda {m2}
clc
adc {m1}
sta {m1}
lda {m1}+1
adc #0
sta {m1}+1
lda {m1}+2
adc #0
sta {m1}+2
lda {m1}+3
adc #0
sta {m1}+3
//FRAGMENT vbum1=pbuz2_derefidx_vbum1
ldy {m1}
lda ({z2}),y
sta {m1}
//FRAGMENT qssz1=qssz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbum1=vbum1_rol_2
lda {m1}
asl
asl
sta {m1}
//FRAGMENT vwum1=vwum1_rol_2
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum1_rol_6
lda {m1}+1
lsr
sta $ff
lda {m1}
ror
sta {m1}+1
lda #0
ror
sta {m1}
lsr $ff
ror {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum1_ror_4
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum1_rol_vbum2
ldy {m2}
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwum1_bxor_vwum2
lda {m1}
eor {m2}
sta {m1}
lda {m1}+1
eor {m2}+1
sta {m1}+1
//FRAGMENT vbum1=(qbuz2_derefidx_vbuc1)_derefidx_vbum1
ldy #{c1}
lda ({z2}),y
sta $fe
iny
lda ({z2}),y
sta $ff
ldy {m1}
lda ($fe),y
sta {m1}
//FRAGMENT pssz1=qssz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT pssz1=qssz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vwsz1=vwsz1_plus_vwsz2
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vwsz1_le_vwsc1_then_la1
lda #<{c1}
cmp {z1}
lda #>{c1}
sbc {z1}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT vwsz1=vbsc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwsz1=vwsz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwsz1=_neg_vwsz2
sec
lda #0
sbc {z2}
sta {z1}
lda #0
sbc {z2}+1
sta {z1}+1
//FRAGMENT vwsz1_ge_0_then_la1
lda {z1}+1
bpl {la1}
//FRAGMENT vwuz1=vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=_byte0_vwuz2
lda {z2}
sta {z1}
//FRAGMENT _deref_(_deref_qbuc1)=vbuz1
lda {z1}
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT vbuz1=_byte1_vwuz2
lda {z2}+1
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1
lda {c1}
sta {z1}
//FRAGMENT vbuz1=vbuc1
lda #{c1}
sta {z1}
//FRAGMENT vbuz1_lt__deref_pbuc1_then_la1
lda {z1}
cmp {c1}
bcc {la1}
//FRAGMENT vbuz1=_deref_pbuc1_minus_1
ldx {c1}
dex
stx {z1}
//FRAGMENT vbuz1=vbuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
sta {z1}
//FRAGMENT vwuz1=_deref_pwuc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuc1_rol_1
lda {c1}
asl
sta {z1}
//FRAGMENT vwuz1=vwuz2_plus_pwuc1_derefidx_vbuz3
ldy {z3}
clc
lda {z2}
adc {c1},y
sta {z1}
lda {z2}+1
adc {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=pbuc1_derefidx_(_deref_pbuc2)_rol_1
ldy {c2}
lda {c1},y
asl
sta {z1}
//FRAGMENT vwuz1=vwuz2_plus_vbuz3
lda {z3}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vbuz1_eq_vbuc1_then_la1
lda #{c1}
cmp {z1}
beq {la1}
//FRAGMENT _deref_pbuc1=vbuz1
lda {z1}
sta {c1}
//FRAGMENT vbuz1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
sta {z1}
//FRAGMENT 0_neq_vbuz1_then_la1
lda {z1}
bne {la1}
//FRAGMENT vwuz1=_word_pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1_neq_vwuz2_then_la1
lda {z1}+1
cmp {z2}+1
bne {la1}
lda {z1}
cmp {z2}
bne {la1}
//FRAGMENT vduz1=vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
lda {z2}+2
sta {z1}+2
lda {z2}+3
sta {z1}+3
//FRAGMENT vduz1=vduc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
lda #<{c1}>>$10
sta {z1}+2
lda #>{c1}>>$10
sta {z1}+3
//FRAGMENT vwuz1=vbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT 0_eq_vbuz1_then_la1
lda {z1}
beq {la1}
//FRAGMENT vbuz1=_bnot__deref_pbuc1
lda {c1}
eor #$ff
sta {z1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_band_vbuz1
lda {c1}
and {z1}
sta {c1}
//FRAGMENT vwuz1=vwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuc1_ror_7
lda {c1}
rol
rol
and #$01
sta {z1}
//FRAGMENT vbuz1=vbuc1_rol_vbuz2
lda #{c1}
ldy {z2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT _deref_pwuc1=vwuz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
//FRAGMENT vbuz1=vbuz2_rol_1
lda {z2}
asl
sta {z1}
//FRAGMENT pbuz1=qbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuz2_band_vbuc1
lda #{c1}
ldy #0
and ({z2}),y
sta {z1}
//FRAGMENT vbuz1=vbuz2_ror_4
lda {z2}
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=pwuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=vbuz2_ror_6
lda {z2}
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=vbuz2
lda {z2}
ldy {z1}
sta {c1},y
//FRAGMENT _deref_pbuz1=vbuz2
lda {z2}
ldy #0
sta ({z1}),y
//FRAGMENT vbuz1_le__deref_pbuc1_then_la1
lda {c1}
cmp {z1}
bcs {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuz1
lda {z1}
ldy {c2}
sta {c1},y
//FRAGMENT vwuz1=_word_vbuz2
lda {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_rol__deref_pbuc1
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
ldy {c1}
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT pwuc1_derefidx_vbuz1=vwuz2
ldy {z1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2_rol_4
ldy {z2}
lda {c1},y
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_pbuc1_derefidx_vbuz3
lda {z2}
ldy {z3}
ora {c1},y
sta {z1}
//FRAGMENT vwuz1=vwuz2_plus__deref_pwuc1
lda {z2}
clc
adc {c1}
sta {z1}
lda {z2}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vbuz1=vbuz2_rol_4
lda {z2}
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuz3
lda {z2}
ora {z3}
sta {z1}
//FRAGMENT vbuz1_lt_vwuz2_then_la1
lda {z2}+1
bne {la1}
lda {z1}
cmp {z2}
bcc {la1}
//FRAGMENT pwuc1_derefidx_vbuz1=vbuc2
lda #{c2}
ldy {z1}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT vwuz1=vwuz1_plus__deref_pwuc1
clc
lda {z1}
adc {c1}
sta {z1}
lda {z1}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vbuz1=_inc_vbuz1
inc {z1}
//FRAGMENT vbuz1=_deref_(_deref_qbuc1)
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
lda ($fe),y
sta {z1}
//FRAGMENT vduz1=_dword_vbuz2
lda {z2}
sta {z1}
lda #0
sta {z1}+1
sta {z1}+2
sta {z1}+3
//FRAGMENT vduz1=vduz2_band_vbuc1
NO_SYNTHESIS
//FRAGMENT vduz1=vduz2_band_vwuc1
NO_SYNTHESIS
//FRAGMENT vduz1=vduz2_band_vwsc1
NO_SYNTHESIS
//FRAGMENT vduz1=vduz2_band_vduc1
lda {z2}
and #<{c1}
sta {z1}
lda {z2}+1
and #>{c1}
sta {z1}+1
lda {z2}+2
and #<{c1}>>$10
sta {z1}+2
lda {z2}+3
and #>{c1}>>$10
sta {z1}+3
//FRAGMENT vduz1=vduz2_rol_8
lda #0
sta {z1}
lda {z2}
sta {z1}+1
lda {z2}+1
sta {z1}+2
lda {z2}+2
sta {z1}+3
//FRAGMENT vduz1=vduz2_rol_1
lda {z2}
asl
sta {z1}
lda {z2}+1
rol
sta {z1}+1
lda {z2}+2
rol
sta {z1}+2
lda {z2}+3
rol
sta {z1}+3
//FRAGMENT vwuz1_eq_vbuc1_then_la1
lda {z1}+1
bne !+
lda {z1}
cmp #{c1}
beq {la1}
!:
//FRAGMENT vwuz1_neq_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuz1=vbuc2
lda #{c2}
ldy {z1}
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbuz1=vwuc2
ldy {z1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT vbuz1=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
sta {z1}
//FRAGMENT vwuz1=_word0_vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=_byte2_vduz2
lda {z2}+2
sta {z1}
//FRAGMENT vbuz1=vbuz2_rol_2
lda {z2}
asl
asl
sta {z1}
//FRAGMENT pduc1_derefidx_vbuz1=vduz2
ldy {z1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
lda {z2}+2
sta {c1}+2,y
lda {z2}+3
sta {c1}+3,y
//FRAGMENT vduz1=vduz2_ror_1
lda {z2}+3
lsr
sta {z1}+3
lda {z2}+2
ror
sta {z1}+2
lda {z2}+1
ror
sta {z1}+1
lda {z2}
ror
sta {z1}
//FRAGMENT vbuz1=_byte1_vduz2
lda {z2}+1
sta {z1}
//FRAGMENT vbuz1=vbuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1_neq_vbuc1_then_la1
lda #{c1}
cmp {z1}
bne {la1}
//FRAGMENT vbuz1=vbuz2_minus_1
ldx {z2}
dex
stx {z1}
//FRAGMENT vbuz1=vbuz2_ror_vbuz3
lda {z2}
ldy {z3}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {z1}
//FRAGMENT _stackpushbyte_=vbuz1
lda {z1}
pha
//FRAGMENT vbuz1=_dec_vbuz1
dec {z1}
//FRAGMENT vbuz1_neq_0_then_la1
lda {z1}
bne {la1}
//FRAGMENT vduz1=vduz1_plus_vbuc1
lda {z1}
clc
adc #{c1}
sta {z1}
bcc !+
inc {z1}+1
bne !+
inc {z1}+2
bne !+
inc {z1}+3
!:
//FRAGMENT vduz1=vduz1_plus_1
lda {z1}
clc
adc #1
sta {z1}
lda {z1}+1
adc #0
sta {z1}+1
lda {z1}+2
adc #0
sta {z1}+2
lda {z1}+3
adc #0
sta {z1}+3
//FRAGMENT vbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1_le_vbuz2_then_la1
lda {z2}
cmp {z1}
bcs {la1}
//FRAGMENT vwuz1=vbuz2_rol__deref_pbuc1
lda {z2}
ldy {c1}
sta {z1}
lda #0
sta {z1}+1
cpy #0
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT vwuz1=_deref_pwuc1_plus_vwuz2
lda {z2}
clc
adc {c1}
sta {z1}
lda {z2}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=vbuz2
lda {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_vwuz3
lda {z2}
clc
adc {z3}
sta {z1}
lda {z2}+1
adc {z3}+1
sta {z1}+1
//FRAGMENT vbuz1=_byte0_pbuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_byte1_pbuz2
lda {z2}+1
sta {z1}
//FRAGMENT vwuz1_lt__deref_pbuc1_then_la1
lda {z1}+1
bne !+
lda {z1}
cmp {c1}
bcc {la1}
!:
//FRAGMENT vwuz1=_inc_vwuz1
inc {z1}
bne !+
inc {z1}+1
!:
//FRAGMENT vwuz1_lt_vwuz2_then_la1
lda {z1}+1
cmp {z2}+1
bcc {la1}
bne !+
lda {z1}
cmp {z2}
bcc {la1}
!:
//FRAGMENT vbuz1=vbuz2_bor_pbuc1_derefidx_vbuz1
lda {z2}
ldy {z1}
ora {c1},y
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz1
ldy {z1}
lda {c1},y
sta {z1}
//FRAGMENT vbuz1=vbuz1_rol_1
asl {z1}
//FRAGMENT vduz1=vduz1_ror_1
lsr {z1}+3
ror {z1}+2
ror {z1}+1
ror {z1}
//FRAGMENT vbuz1=vbuz1_band_vbuc1
lda #{c1}
and {z1}
sta {z1}
//FRAGMENT vwuz1=vwuz1_plus_pwuc1_derefidx_vbuz2
ldy {z2}
clc
lda {z1}
adc {c1},y
sta {z1}
lda {z1}+1
adc {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=vbuc1_rol_vbuz1
lda #{c1}
ldy {z1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=vbuz1_ror_4
lda {z1}
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuz1_ror_6
lda {z1}
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vwuz1=vwuz1_rol__deref_pbuc1
ldy {c1}
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT vbuz1=vbuz1_bor_vbuz2
lda {z1}
ora {z2}
sta {z1}
//FRAGMENT vduz1=vduz1_band_vbuc1
NO_SYNTHESIS
//FRAGMENT vduz1=vduz1_band_vwuc1
NO_SYNTHESIS
//FRAGMENT vduz1=vduz1_band_vwsc1
NO_SYNTHESIS
//FRAGMENT vduz1=vduz1_band_vduc1
lda {z1}
and #<{c1}
sta {z1}
lda {z1}+1
and #>{c1}
sta {z1}+1
lda {z1}+2
and #<{c1}>>$10
sta {z1}+2
lda {z1}+3
and #>{c1}>>$10
sta {z1}+3
//FRAGMENT vbuz1=vbuz2_ror_vbuz1
lda {z2}
ldy {z1}
cpy #0
beq !e+
!:
lsr
dey
bne !-
!e:
sta {z1}
//FRAGMENT vwuz1=_deref_pwuc1_plus_vwuz1
clc
lda {z1}
adc {c1}
sta {z1}
lda {z1}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_plus_vwuz2
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_plus_vbuz2
lda {z2}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vduz1=vduz1_rol_1
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
//FRAGMENT vduz1=vduz1_rol_8
lda {z1}+2
sta {z1}+3
lda {z1}+1
sta {z1}+2
lda {z1}
sta {z1}+1
lda #0
sta {z1}
//FRAGMENT vbuz1=vbuz1_rol_4
lda {z1}
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1_lt_vbuc1_then_la1
lda {z1}
cmp #{c1}
bcc {la1}
//FRAGMENT vwuz1_le_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bne !+
lda {z1}
cmp #<{c1}
!:
bcc {la1}
beq {la1}
//FRAGMENT vbuz1=vwuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
//FRAGMENT vwuz1_lt_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT _deref_pduc1=vduc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
lda #<{c2}>>$10
sta {c1}+2
lda #>{c2}>>$10
sta {c1}+3
//FRAGMENT vbsz1=pbsc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
//FRAGMENT vwuz1=vwuz2_ror_3
lda {z2}+1
lsr
sta {z1}+1
lda {z2}
ror
sta {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
//FRAGMENT vwuz1=vwuz2_rol_1
lda {z2}
asl
sta {z1}
lda {z2}+1
rol
sta {z1}+1
//FRAGMENT pwuz1=pwuc1_plus_vwuz2
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT _deref_pwuz1=vwuz2
ldy #0
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
//FRAGMENT pbuz1=pbuc1_plus_vwuz2
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbsz1=vbsz1_minus_1
dec {z1}
//FRAGMENT vbuz1=vbuz1_ror_1
lsr {z1}
//FRAGMENT vwuz1=vwuz2_ror_2
lda {z2}+1
lsr
sta {z1}+1
lda {z2}
ror
sta {z1}
lsr {z1}+1
ror {z1}
//FRAGMENT vbsz1=vbsz1_minus_2
dec {z1}
dec {z1}
//FRAGMENT vbuz1=vbuz1_ror_2
lda {z1}
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=vwuz2_ror_1
lda {z2}+1
lsr
sta {z1}+1
lda {z2}
ror
sta {z1}
//FRAGMENT vbsz1=vbsz1_minus_vbsc1
lda {z1}
sec
sbc #{c1}
sta {z1}
//FRAGMENT vbsz1_ge_0_then_la1
lda {z1}
cmp #0
bpl {la1}
//FRAGMENT vbuz1=vbuz2_plus_vbuz3
lda {z2}
clc
adc {z3}
sta {z1}
//FRAGMENT vwuz1=vwuz2_rol_2
lda {z2}
asl
sta {z1}
lda {z2}+1
rol
sta {z1}+1
asl {z1}
rol {z1}+1
//FRAGMENT pduz1=pduc1_plus_vwuz2
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT _deref_pduz1=vduz2
ldy #0
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
iny
lda {z2}+2
sta ({z1}),y
iny
lda {z2}+3
sta ({z1}),y
//FRAGMENT vduz1=vduz1_plus_vwuz2
lda {z1}
clc
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
lda {z1}+2
adc #0
sta {z1}+2
lda {z1}+3
adc #0
sta {z1}+3
//FRAGMENT vwuz1=_word_vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_minus_vwuz3
lda {z2}
sec
sbc {z3}
sta {z1}
lda {z2}+1
sbc {z3}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_rol_7
lda {z2}+1
lsr
lda {z2}
ror
sta {z1}+1
lda #0
ror
sta {z1}
//FRAGMENT vwuz1=vwuz2_bxor_vwuz3
lda {z2}
eor {z3}
sta {z1}
lda {z2}+1
eor {z3}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_ror_9
lda {z2}+1
lsr
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_rol_8
lda {z2}
sta {z1}+1
lda #0
sta {z1}
//FRAGMENT _deref_pbuc1_neq_pbuc2_derefidx_vbuz1_then_la1
lda {c1}
ldy {z1}
cmp {c2},y
bne {la1}
//FRAGMENT vduz1=_dword_vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
lda #0
sta {z1}+2
sta {z1}+3
//FRAGMENT vwuz1_neq_0_then_la1
lda {z1}
ora {z1}+1
bne {la1}
//FRAGMENT vbuz1_eq_0_then_la1
lda {z1}
beq {la1}
//FRAGMENT vduz1=vduz1_plus_vduz2
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
lda {z1}+2
adc {z2}+2
sta {z1}+2
lda {z1}+3
adc {z2}+3
sta {z1}+3
//FRAGMENT vwuz1=vwuz1_ror_1
lsr {z1}+1
ror {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuc1
lda #{c1}
ora {z2}
sta {z1}
//FRAGMENT vwuz1_ge_vwuz2_then_la1
lda {z2}+1
cmp {z1}+1
bne !+
lda {z2}
cmp {z1}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwuz1=vwuz1_minus_vwuz2
lda {z1}
sec
sbc {z2}
sta {z1}
lda {z1}+1
sbc {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_1
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT vwuz1=_dec_vwuz1
lda {z1}
bne !+
dec {z1}+1
!:
dec {z1}
//FRAGMENT vwuz1=vwuz1_rol_1
asl {z1}
rol {z1}+1
//FRAGMENT vwuz1=vwuz1_bor_vbuc1
lda #{c1}
ora {z1}
sta {z1}
//FRAGMENT vduz1=_dword__deref_pwuz2
ldy #0
sty {z1}+2
sty {z1}+3
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vduz1=_deref_pduz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
iny
lda ({z2}),y
sta {z1}+2
iny
lda ({z2}),y
sta {z1}+3
//FRAGMENT vduz1=vduz2_plus_vduz3
lda {z2}
clc
adc {z3}
sta {z1}
lda {z2}+1
adc {z3}+1
sta {z1}+1
lda {z2}+2
adc {z3}+2
sta {z1}+2
lda {z2}+3
adc {z3}+3
sta {z1}+3
//FRAGMENT vbuz1=vbuz1_rol_vbuz2
lda {z1}
ldy {z2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=_bnot__deref_pbuz2
ldy #0
lda ({z2}),y
eor #$ff
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_band_vbuz2
lda {c1}
and {z2}
sta {z1}
//FRAGMENT vwuz1=vwuz1_bxor_vwuz2
lda {z1}
eor {z2}
sta {z1}
lda {z1}+1
eor {z2}+1
sta {z1}+1
//FRAGMENT pbuz1=pbuc1_plus_vwuz1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_rol_2
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
//FRAGMENT vbuz1=vbuz2_bor_vbuz1
lda {z1}
ora {z2}
sta {z1}
//FRAGMENT pwuz1=pwuc1_plus_vwuz1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=vbuz1_plus_vbuz2
lda {z1}
clc
adc {z2}
sta {z1}
//FRAGMENT pduz1=pduc1_plus_vwuz1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuc1_band_vbuz1
lda {c1}
and {z1}
sta {z1}
//FRAGMENT vwuz1_eq_vwuc1_then_la1
lda {z1}
cmp #<{c1}
bne !+
lda {z1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT vduz1=vbuc1
lda #{c1}
sta {z1}
lda #0
sta {z1}+1
sta {z1}+2
sta {z1}+3
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_plus_1
ldy {z1}
lda {c1},y
inc
sta {c1},y
//FRAGMENT vwuz1=vwuz1_plus_vwuc1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=vbuz1_plus_2
lda {z1}
clc
adc #2
sta {z1}
//FRAGMENT vwuz1=_inc_vwuz2
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vduz1=vwuc1
NO_SYNTHESIS
//FRAGMENT vduz1=vwsc1
NO_SYNTHESIS
//FRAGMENT vwuz1=vwuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbuz1=vbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
//FRAGMENT vbuz1=vbuz1_plus_1
inc {z1}
//FRAGMENT _deref_pbuz1=_deref_pbuz1_bor_vbuz2
lda {z2}
ldy #0
ora ({z1}),y
sta ({z1}),y
//FRAGMENT pbuz1=pbuz2_plus_vwuz3
lda {z2}
clc
adc {z3}
sta {z1}
lda {z2}+1
adc {z3}+1
sta {z1}+1
//FRAGMENT vduz1=_deref_pduc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
lda {c1}+2
sta {z1}+2
lda {c1}+3
sta {z1}+3
//FRAGMENT vwuz1=vwuc1_rol_vbuz2
ldy {z2}
lda #<{c1}
sta {z1}
lda #>{c1}+1
sta {z1}+1
cpy #0
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT vwuz1=vwuz2_rol_vbuz3
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
ldy {z3}
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT vduz1=vduz2_plus_vwuz3
lda {z2}
clc
adc {z3}
sta {z1}
lda {z2}+1
adc {z3}+1
sta {z1}+1
lda {z2}+2
adc #0
sta {z1}+2
lda {z2}+3
adc #0
sta {z1}+3
//FRAGMENT vduz1=vduz2_plus_vbuz3
lda {z3}
clc
adc {z2}
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
lda {z2}+2
adc #0
sta {z1}+2
lda {z2}+3
adc #0
sta {z1}+3
//FRAGMENT vbuz1_lt_vbuz2_then_la1
lda {z1}
cmp {z2}
bcc {la1}
//FRAGMENT vwuz1_neq_vbuc1_then_la1
lda {z1}+1
bne {la1}
lda {z1}
cmp #{c1}
bne {la1}
//FRAGMENT vwuz1=vwuz1_band_vbuc1
lda #{c1}
and {z1}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT pbuz1=pbuz2_plus_vwuz1
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vduz1=vduz1_plus_vbuz2
lda {z2}
clc
adc {z1}
sta {z1}
lda {z1}+1
adc #0
sta {z1}+1
lda {z1}+2
adc #0
sta {z1}+2
lda {z1}+3
adc #0
sta {z1}+3
//FRAGMENT vwuz1=vwuz1_rol_vbuz2
ldy {z2}
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT vbuaa=_byte1_vwum1
lda {m1}+1
//FRAGMENT vbuxx=_byte1_vwum1
ldx {m1}+1
//FRAGMENT vbum1=vbuaa_band_vbuc1
and #{c1}
sta {m1}
//FRAGMENT vbum1=vbuxx_band_vbuc1
txa
and #{c1}
sta {m1}
//FRAGMENT vbum1=vbuyy_band_vbuc1
tya
and #{c1}
sta {m1}
//FRAGMENT vbuaa=vbum1_band_vbuc1
lda #{c1}
and {m1}
//FRAGMENT vbuaa=vbuaa_band_vbuc1
and #{c1}
//FRAGMENT vbuaa=vbuxx_band_vbuc1
txa
and #{c1}
//FRAGMENT vbuaa=vbuyy_band_vbuc1
tya
and #{c1}
//FRAGMENT vbuxx=vbum1_band_vbuc1
lda #{c1}
and {m1}
tax
//FRAGMENT vbuxx=vbuaa_band_vbuc1
and #{c1}
tax
//FRAGMENT vbuxx=vbuxx_band_vbuc1
txa
and #{c1}
tax
//FRAGMENT vbuxx=vbuyy_band_vbuc1
tya
and #{c1}
tax
//FRAGMENT vbuyy=vbum1_band_vbuc1
lda #{c1}
and {m1}
tay
//FRAGMENT vbuyy=vbuaa_band_vbuc1
and #{c1}
tay
//FRAGMENT vbuyy=vbuxx_band_vbuc1
txa
and #{c1}
tay
//FRAGMENT vbuyy=vbuyy_band_vbuc1
tya
and #{c1}
tay
//FRAGMENT vbum1_neq_vbuaa_then_la1
cmp {m1}
bne {la1}
//FRAGMENT vbuaa=_byte_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte_vwum1
ldx {m1}
//FRAGMENT vbum1=vbuaa_minus_1
sec
sbc #1
sta {m1}
//FRAGMENT vbuaa=_byte0_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte0_vwum1
ldx {m1}
//FRAGMENT _deref_(_deref_qbuc1)=vbuaa
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT _deref_(_deref_qbuc1)=vbuxx
txa
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT _deref_(_deref_qbuc1)=vbuyy
tya
ldy {c1}
sty $fe
ldy {c1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT vbuaa=_deref_pbuc1
lda {c1}
//FRAGMENT vbuxx=_deref_pbuc1
ldx {c1}
//FRAGMENT vbuaa_lt__deref_pbuc1_then_la1
cmp {c1}
bcc {la1}
//FRAGMENT vbuaa=_deref_pbuc1_minus_1
lda {c1}
sec
sbc #1
//FRAGMENT vbum1=vbuaa
sta {m1}
//FRAGMENT vbuaa=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
//FRAGMENT vbuxx=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
tax
//FRAGMENT vbuyy=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
tay
//FRAGMENT vbuaa=vbum1
lda {m1}
//FRAGMENT vbuxx=vbum1
ldx {m1}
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
//FRAGMENT vbuxx_eq_vbuc1_then_la1
cpx #{c1}
beq {la1}
//FRAGMENT _deref_pbuc1=vbuaa
sta {c1}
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
//FRAGMENT _deref_pbuc1=vbuxx
stx {c1}
//FRAGMENT vbuaa=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_(_deref_pbuc2)
ldx {c2}
ldy {c1},x
//FRAGMENT 0_neq_vbuaa_then_la1
cmp #0
bne {la1}
//FRAGMENT vbum1=vbuxx
stx {m1}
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
//FRAGMENT vbuaa_le__deref_pbuc1_then_la1
ldy {c1}
sta $ff
cpy $ff
bcs {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuaa
ldy {c2}
sta {c1},y
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuxx
ldy {c2}
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuyy
tya
ldy {c2}
sta {c1},y
//FRAGMENT vwum1=_word_vbuaa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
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
//FRAGMENT _stackpushbyte_=vbuaa
pha
//FRAGMENT vbuaa=_byte0_vdum1
lda {m1}
//FRAGMENT vbuxx=_byte0_vdum1
ldx {m1}
//FRAGMENT vbuaa=_byte1_vdum1
lda {m1}+1
//FRAGMENT vbuxx=_byte1_vdum1
ldx {m1}+1
//FRAGMENT vbuaa=_byte2_vdum1
lda {m1}+2
//FRAGMENT vbuxx=_byte2_vdum1
ldx {m1}+2
//FRAGMENT vbuaa=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
//FRAGMENT vbuxx=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
tax
//FRAGMENT vbuaa=vbuc1_plus_vbum1
lda #{c1}
clc
adc {m1}
//FRAGMENT vbuxx=vbuc1_plus_vbum1
lda #{c1}
clc
adc {m1}
tax
//FRAGMENT vbuaa_lt__deref_pbuz1_then_la1
tax
ldy #0
lda ({z1}),y
sta $ff
cpx $ff
bcc {la1}
//FRAGMENT vbuxx_lt__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
sta $ff
cpx $ff
bcc {la1}
//FRAGMENT vbuyy_lt__deref_pbuz1_then_la1
tya
tax
ldy #0
lda ({z1}),y
sta $ff
cpx $ff
bcc {la1}
//FRAGMENT vbuxx_gt_0_then_la1
cpx #0
bne {la1}
//FRAGMENT vbuaa_lt_vbum1_then_la1
cmp {m1}
bcc {la1}
//FRAGMENT vwum1=_word_vbuyy
tya
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1
ldy {m1}
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1
ldy {m1}
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1
ldx {m1}
ldy {c1},x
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
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx
lda {c1},x
sta {m1}
//FRAGMENT pbuz1_derefidx_vbum2=vbuaa
ldy {m2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vbuxx
ldy {m2}
txa
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vbuyy
tya
ldy {m2}
sta ({z1}),y
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx
lda {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy
lda {c1},y
//FRAGMENT vbum1_lt_vbuxx_then_la1
cpx {m1}
beq !+
bcs {la1}
!:
//FRAGMENT pbuc1_derefidx_vbum1=vbuxx
ldy {m1}
txa
sta {c1},y
//FRAGMENT vbuaa_le_vbum1_then_la1
ldy {m1}
sta $ff
cpy $ff
bcs {la1}
//FRAGMENT vbuaa=(qbuz1_derefidx_vbuc1)_derefidx_vbum2
ldy #{c1}
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy {m2}
lda ($fe),y
//FRAGMENT vbuxx=(qbuz1_derefidx_vbuc1)_derefidx_vbum2
ldy #{c1}
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy {m2}
lda ($fe),y
tax
//FRAGMENT vbuyy=(qbuz1_derefidx_vbuc1)_derefidx_vbum2
ldy #{c1}
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy {m2}
lda ($fe),y
tay
//FRAGMENT vbum1=(qbuz2_derefidx_vbuc1)_derefidx_vbuxx
ldy #{c1}
stx $fd
lda ({z2}),y
sta $fe
iny
lda ({z2}),y
sta $ff
ldy $fd
lda ($fe),y
sta {m1}
//FRAGMENT vbuaa=(qbuz1_derefidx_vbuc1)_derefidx_vbuxx
ldy #{c1}
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
//FRAGMENT vbuxx=(qbuz1_derefidx_vbuc1)_derefidx_vbuxx
ldy #{c1}
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
tax
//FRAGMENT vbuyy=(qbuz1_derefidx_vbuc1)_derefidx_vbuxx
ldy #{c1}
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
tay
//FRAGMENT vbuxx_neq_vbuc1_then_la1
cpx #{c1}
bne {la1}
//FRAGMENT vbuaa_neq_vbuc1_then_la1
cmp #{c1}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbum1=vbuyy
tya
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbum1
lda {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=vbuxx
txa
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=vbuyy
tya
sta {c1},x
//FRAGMENT vbuaa=vbum1_plus_1
lda {m1}
inc
//FRAGMENT vbuxx=vbum1_plus_1
ldx {m1}
inx
//FRAGMENT vbum1=pbuz2_derefidx_vbuaa
tay
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuyy
lda ({z2}),y
sta {m1}
//FRAGMENT vbuaa=pbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
//FRAGMENT vbuaa=pbuz1_derefidx_vbuaa
tay
lda ({z1}),y
//FRAGMENT vbuaa=pbuz1_derefidx_vbuxx
txa
tay
lda ({z1}),y
//FRAGMENT vbuaa=pbuz1_derefidx_vbuyy
lda ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
tax
//FRAGMENT vbuxx=pbuz1_derefidx_vbuaa
tay
lda ({z1}),y
tax
//FRAGMENT vbuxx=pbuz1_derefidx_vbuxx
txa
tay
lda ({z1}),y
tax
//FRAGMENT vbuxx=pbuz1_derefidx_vbuyy
lda ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
tay
//FRAGMENT vbuyy=pbuz1_derefidx_vbuaa
tay
lda ({z1}),y
tay
//FRAGMENT vbuyy=pbuz1_derefidx_vbuxx
txa
tay
lda ({z1}),y
tay
//FRAGMENT vbuyy=pbuz1_derefidx_vbuyy
lda ({z1}),y
tay
//FRAGMENT vbuxx_neq_vbum1_then_la1
cpx {m1}
bne {la1}
//FRAGMENT vbuaa=vbum1_minus_1
lda {m1}
sec
sbc #1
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
//FRAGMENT vbum1=vbuaa_rol_1
asl
sta {m1}
//FRAGMENT vbum1=vbuxx_rol_1
txa
asl
sta {m1}
//FRAGMENT vbum1=vbuyy_rol_1
tya
asl
sta {m1}
//FRAGMENT vbuaa=vbuaa_rol_1
asl
//FRAGMENT vbuaa=vbuxx_rol_1
txa
asl
//FRAGMENT vbuaa=vbuyy_rol_1
tya
asl
//FRAGMENT vbuxx=vbuaa_rol_1
asl
tax
//FRAGMENT vbuxx=vbuxx_rol_1
txa
asl
tax
//FRAGMENT vbuxx=vbuyy_rol_1
tya
asl
tax
//FRAGMENT vbuyy=vbuaa_rol_1
asl
tay
//FRAGMENT vbuyy=vbuxx_rol_1
txa
asl
tay
//FRAGMENT vbuyy=vbuyy_rol_1
tya
asl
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
//FRAGMENT vbum1=vbuaa_rol_4
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=vbuxx_rol_4
txa
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=vbuyy_rol_4
tya
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
//FRAGMENT vbuaa=vbuaa_rol_4
asl
asl
asl
asl
//FRAGMENT vbuaa=vbuxx_rol_4
txa
asl
asl
asl
asl
//FRAGMENT vbuaa=vbuyy_rol_4
tya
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
//FRAGMENT vbuxx=vbuaa_rol_4
asl
asl
asl
asl
tax
//FRAGMENT vbuxx=vbuxx_rol_4
txa
asl
asl
asl
asl
tax
//FRAGMENT vbuxx=vbuyy_rol_4
tya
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
//FRAGMENT vbuyy=vbuaa_rol_4
asl
asl
asl
asl
tay
//FRAGMENT vbuyy=vbuxx_rol_4
txa
asl
asl
asl
asl
tay
//FRAGMENT vbuyy=vbuyy_rol_4
tya
asl
asl
asl
asl
tay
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
//FRAGMENT vbuaa=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
//FRAGMENT vbuaa=vbum1_plus_vbuxx
txa
clc
adc {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuyy
tya
clc
adc {m1}
//FRAGMENT vbuxx=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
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
//FRAGMENT vbuyy=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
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
//FRAGMENT vbum1=vbuaa_plus_vbum2
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbum1=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbuaa_plus_vbum1
clc
adc {m1}
//FRAGMENT vbuaa=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
//FRAGMENT vbuaa=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbuaa_plus_vbum1
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
tax
//FRAGMENT vbuxx=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=vbuaa_plus_vbum1
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbuaa_plus_vbuxx
stx $ff
clc
adc $ff
tay
//FRAGMENT vbuyy=vbuaa_plus_vbuyy
sty $ff
clc
adc $ff
tay
//FRAGMENT vbum1=vbuxx_plus_vbum2
txa
clc
adc {m2}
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
//FRAGMENT vbuaa=vbuxx_plus_vbum1
txa
clc
adc {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbuxx
txa
asl
//FRAGMENT vbuaa=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbuxx_plus_vbum1
txa
clc
adc {m1}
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
//FRAGMENT vbuyy=vbuxx_plus_vbum1
txa
clc
adc {m1}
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
//FRAGMENT vbum1=vbuyy_plus_vbum2
tya
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbum1=vbuyy_plus_vbuyy
tya
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_plus_vbum1
tya
clc
adc {m1}
//FRAGMENT vbuaa=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
//FRAGMENT vbuaa=vbuyy_plus_vbuyy
tya
asl
//FRAGMENT vbuxx=vbuyy_plus_vbum1
tya
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
tax
//FRAGMENT vbuxx=vbuyy_plus_vbuyy
tya
asl
tax
//FRAGMENT vbuyy=vbuyy_plus_vbum1
tya
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbuyy_plus_vbuxx
txa
sty $ff
clc
adc $ff
tay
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
//FRAGMENT vbuaa=vbuaa_bor_vbuc1
ora #{c1}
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
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
tax
//FRAGMENT vbuxx_lt_vbum1_then_la1
cpx {m1}
bcc {la1}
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
//FRAGMENT vwum1=pwuz2_derefidx_vbuaa
tay
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=pwuz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=pwuz2_derefidx_vbuyy
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT 0_neq_vbuxx_then_la1
cpx #0
bne {la1}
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
//FRAGMENT vbuaa=vbum1_rol_2
lda {m1}
asl
asl
//FRAGMENT vbuyy=vbum1_rol_2
lda {m1}
asl
asl
tay
//FRAGMENT vbuyy=vbuc1_plus_vbum1
lda #{c1}
clc
adc {m1}
tay
//FRAGMENT vbum1=vbuc1_plus_vbuaa
clc
adc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_plus_vbuaa
clc
adc #{c1}
//FRAGMENT vbuxx=vbuc1_plus_vbuaa
clc
adc #{c1}
tax
//FRAGMENT vbuyy=vbuc1_plus_vbuaa
clc
adc #{c1}
tay
//FRAGMENT vbum1=vbuc1_plus_vbuxx
txa
clc
adc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_plus_vbuxx
txa
clc
adc #{c1}
//FRAGMENT vbuxx=vbuc1_plus_vbuxx
txa
clc
adc #{c1}
tax
//FRAGMENT vbuyy=vbuc1_plus_vbuxx
txa
clc
adc #{c1}
tay
//FRAGMENT vbum1=vbuc1_plus_vbuyy
tya
clc
adc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_plus_vbuyy
tya
clc
adc #{c1}
//FRAGMENT vbuxx=vbuc1_plus_vbuyy
tya
clc
adc #{c1}
tax
//FRAGMENT vbuyy=vbuc1_plus_vbuyy
tya
clc
adc #{c1}
tay
//FRAGMENT vbuaa=vbum1_rol_vbuc1
lda {m1}
ldy #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuxx=vbum1_rol_vbuc1
lda {m1}
ldx #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbum1_rol_vbuc1
lda {m1}
ldy #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vwum1=vwuc1_rol_vbuaa
tay
lda #<{c1}
sta {m1}
lda #>{c1}+1
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwuc1_rol_vbuxx
lda #<{c1}
sta {m1}
lda #>{c1}+1
sta {m1}+1
cpx #0
beq !e+
!:
asl {m1}
rol {m1}+1
dex
bne !-
!e:
//FRAGMENT vwum1=vwuc1_rol_vbuyy
lda #<{c1}
sta {m1}
lda #>{c1}+1
sta {m1}+1
cpy #0
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwum2_rol_vbuxx
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
cpx #0
beq !e+
!:
asl {m1}
rol {m1}+1
dex
bne !-
!e:
//FRAGMENT vwum1=vwum2_rol_vbuyy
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
//FRAGMENT vdum1=vdum2_plus_vbuaa
clc
adc {m2}
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
lda {m2}+2
adc #0
sta {m1}+2
lda {m2}+3
adc #0
sta {m1}+3
//FRAGMENT vdum1=vdum2_plus_vbuxx
txa
clc
adc {m2}
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
lda {m2}+2
adc #0
sta {m1}+2
lda {m2}+3
adc #0
sta {m1}+3
//FRAGMENT vdum1=vdum2_plus_vbuyy
tya
clc
adc {m2}
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
lda {m2}+2
adc #0
sta {m1}+2
lda {m2}+3
adc #0
sta {m1}+3
//FRAGMENT vbuaa_lt_vbuc1_then_la1
cmp #{c1}
bcc {la1}
//FRAGMENT vbuaa=vbuaa_plus_2
clc
adc #2
//FRAGMENT vbuxx=vbuxx_plus_2
inx
inx
//FRAGMENT vwum1=_word_pbuz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_pbuz2_derefidx_vbuyy
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1_rol_4
ldy #{c1}
lda ({z1}),y
asl
asl
asl
asl
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1_rol_4
ldy #{c1}
lda ({z1}),y
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1_rol_4
ldy #{c1}
lda ({z1}),y
asl
asl
asl
asl
tay
//FRAGMENT pssz1=qssz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT pssz1=qssz2_derefidx_vbuyy
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbuaa=vbum1_bor_vbum2
lda {m1}
ora {m2}
//FRAGMENT vbuxx=vbum1_bor_vbum2
lda {m1}
ora {m2}
tax
//FRAGMENT vbuyy=vbum1_bor_vbum2
lda {m1}
ora {m2}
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
//FRAGMENT vbum1=vbum2_bor_vbuxx
txa
ora {m2}
sta {m1}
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
//FRAGMENT vbum1=vbum2_bor_vbuyy
tya
ora {m2}
sta {m1}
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
//FRAGMENT vbum1=vbuaa_bor_vbum2
ora {m2}
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_vbum1
ora {m1}
//FRAGMENT vbuxx=vbuaa_bor_vbum1
ora {m1}
tax
//FRAGMENT vbuyy=vbuaa_bor_vbum1
ora {m1}
tay
//FRAGMENT vbum1=vbuaa_bor_vbuaa
sta {m1}
//FRAGMENT vbuaa_lt_vwum1_then_la1
ldy {m1}+1
bne {la1}
cmp {m1}
bcc {la1}
//FRAGMENT vbuxx_lt_vbuc1_then_la1
cpx #{c1}
bcc {la1}
//FRAGMENT vbum1=(qbuz2_derefidx_vbuc1)_derefidx_vbuaa
ldy #{c1}
tax
stx $fd
lda ({z2}),y
sta $fe
iny
lda ({z2}),y
sta $ff
ldy $fd
lda ($fe),y
sta {m1}
//FRAGMENT vbuaa=(qbuz1_derefidx_vbuc1)_derefidx_vbuaa
ldy #{c1}
tax
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
//FRAGMENT vbuxx=(qbuz1_derefidx_vbuc1)_derefidx_vbuaa
ldy #{c1}
tax
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
tax
//FRAGMENT vbuyy=(qbuz1_derefidx_vbuc1)_derefidx_vbuaa
ldy #{c1}
tax
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
tay
//FRAGMENT vbum1=(qbuz2_derefidx_vbuc1)_derefidx_vbuyy
tya
ldy #{c1}
tax
stx $fd
lda ({z2}),y
sta $fe
iny
lda ({z2}),y
sta $ff
ldy $fd
lda ($fe),y
sta {m1}
//FRAGMENT vbuaa=(qbuz1_derefidx_vbuc1)_derefidx_vbuyy
tya
ldy #{c1}
tax
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
//FRAGMENT vbuxx=(qbuz1_derefidx_vbuc1)_derefidx_vbuyy
tya
ldy #{c1}
tax
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
tax
//FRAGMENT vbuyy=(qbuz1_derefidx_vbuc1)_derefidx_vbuyy
tya
ldy #{c1}
tax
stx $fd
lda ({z1}),y
sta $fe
iny
lda ({z1}),y
sta $ff
ldy $fd
lda ($fe),y
tay
//FRAGMENT vbum1_lt_vbuaa_then_la1
cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuxx_ge_vbum1_then_la1
cpx {m1}
bcs {la1}
//FRAGMENT vbum1=vbuaa_rol_2
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuaa_rol_2
asl
asl
//FRAGMENT vbuxx=vbuaa_rol_2
asl
asl
tax
//FRAGMENT vbuyy=vbuaa_rol_2
asl
asl
tay
//FRAGMENT vbuaa=vbuxx_rol_2
txa
asl
asl
//FRAGMENT vbuyy=vbuxx_rol_2
txa
asl
asl
tay
//FRAGMENT vbum1=vbuyy_rol_2
tya
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_rol_2
tya
asl
asl
//FRAGMENT vbuxx=vbuyy_rol_2
tya
asl
asl
tax
//FRAGMENT vbuyy=vbuyy_rol_2
tya
asl
asl
tay
//FRAGMENT vdum1=pduc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
lda {c1}+2,y
sta {m1}+2
lda {c1}+3,y
sta {m1}+3
//FRAGMENT vdum1=pduc1_derefidx_vbuxx
lda {c1},x
sta {m1}
lda {c1}+1,x
sta {m1}+1
lda {c1}+2,x
sta {m1}+2
lda {c1}+3,x
sta {m1}+3
//FRAGMENT vdum1=pduc1_derefidx_vbuyy
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
lda {c1}+2,y
sta {m1}+2
lda {c1}+3,y
sta {m1}+3
//FRAGMENT vbuaa_eq_0_then_la1
cmp #0
beq {la1}
//FRAGMENT vbum1_le_vbuxx_then_la1
cpx {m1}
bcs {la1}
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
//FRAGMENT vbuaa=_byte0_pbuz1
lda {z1}
//FRAGMENT vbuxx=_byte0_pbuz1
ldx {z1}
//FRAGMENT vbuaa=_byte1_pbuz1
lda {z1}+1
//FRAGMENT vbuxx=_byte1_pbuz1
ldx {z1}+1
//FRAGMENT vbuaa_ge_vbum1_then_la1
cmp {m1}
bcs {la1}
//FRAGMENT vbuxx=vbuxx_minus_vbum1
txa
sec
sbc {m1}
tax
//FRAGMENT vbum1=vbum1_minus_vbuaa
eor #$ff
sec
adc {m1}
sta {m1}
//FRAGMENT vbuxx=vbuxx_minus_vbuaa
sta $ff
txa
sec
sbc $ff
tax
//FRAGMENT vbum1=vbum1_minus_vbuxx
txa
eor #$ff
sec
adc {m1}
sta {m1}
//FRAGMENT vbuxx=vbuxx_minus_vbuxx
lda #0
tax
//FRAGMENT vbum1=vbum1_minus_vbuyy
tya
eor #$ff
sec
adc {m1}
sta {m1}
//FRAGMENT vbuxx=vbuxx_minus_vbuyy
txa
sty $ff
sec
sbc $ff
tax
//FRAGMENT vbuxx_lt__deref_pbuc1_then_la1
cpx {c1}
bcc {la1}
//FRAGMENT vbuxx=_deref_pbuc1_minus_1
ldx {c1}
dex
//FRAGMENT 0_eq_vbuxx_then_la1
cpx #0
beq {la1}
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
//FRAGMENT vbuxx_le__deref_pbuc1_then_la1
lda {c1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuyy=_byte0_vwum1
ldy {m1}
//FRAGMENT _deref_pbuc1=vbuyy
sty {c1}
//FRAGMENT vbuyy=_byte1_vwum1
ldy {m1}+1
//FRAGMENT vbuyy=vbum1
ldy {m1}
//FRAGMENT vbuyy=_byte0_pbuz1
ldy {z1}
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
//FRAGMENT vbuyy_lt__deref_pbuc1_then_la1
cpy {c1}
bcc {la1}
//FRAGMENT vbuyy=_inc_vbuyy
iny
//FRAGMENT vbum1_ge_vbuxx_then_la1
lda {m1}
stx $ff
cmp $ff
bcs {la1}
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
//FRAGMENT vbum1_lt_vbuyy_then_la1
cpy {m1}
beq !+
bcs {la1}
!:
//FRAGMENT _stackpushbyte_=vbuxx
txa
pha
//FRAGMENT _stackpushbyte_=vbuyy
tya
pha
//FRAGMENT vbuxx_eq_0_then_la1
cpx #0
beq {la1}
//FRAGMENT vbuyy_eq_0_then_la1
cpy #0
beq {la1}
//FRAGMENT vbuyy_neq_vbuc1_then_la1
cpy #{c1}
bne {la1}
//FRAGMENT vbsxx=_inc_vbsxx
inx
//FRAGMENT vbsyy=_sbyte_vwum1
ldy {m1}
//FRAGMENT vbsyy=_inc_vbsyy
iny
//FRAGMENT vbuaa=vbuyy
tya
//FRAGMENT vbuxx=vbuaa
tax
//FRAGMENT vbuxx=vbuyy
tya
tax
//FRAGMENT vbuyy=vbuaa
tay
//FRAGMENT vbuaa=vbuc1
lda #{c1}
//FRAGMENT 0_eq_vbuyy_then_la1
cpy #0
beq {la1}
//FRAGMENT vbuyy_eq_vbuc1_then_la1
cpy #{c1}
beq {la1}
//FRAGMENT vbuyy=_byte_vwum1
ldy {m1}
//FRAGMENT vbuyy=_deref_pbuc1
ldy {c1}
//FRAGMENT pbuc1_derefidx_vbuxx=vbuaa
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuaa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuxx
tay
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=vbuxx
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuyy
tax
tya
sta {c1},x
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
//FRAGMENT vbuyy=_byte0_vdum1
ldy {m1}
//FRAGMENT vbuyy=_byte1_vdum1
ldy {m1}+1
//FRAGMENT vbuyy=_byte2_vdum1
ldy {m1}+2
//FRAGMENT vbum1_neq_vbuxx_then_la1
cpx {m1}
bne {la1}
//FRAGMENT vbum1_neq_vbuyy_then_la1
cpy {m1}
bne {la1}
//FRAGMENT vbum1=vbuyy_minus_1
tya
sec
sbc #1
sta {m1}
//FRAGMENT vbuyy_le_vbum1_then_la1
lda {m1}
sty $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuaa_le_vbuxx_then_la1
tay
sty $ff
cpx $ff
bcs  {la1}
//FRAGMENT vbuyy_lt_vbum1_then_la1
cpy {m1}
bcc {la1}
//FRAGMENT vbuyy=vbum1_plus_1
ldy {m1}
iny
//FRAGMENT vbum1=vbuyy_bor_vbuaa
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuxx_neq_vbuaa_then_la1
tay
stx $ff
cpy $ff
bne {la1}
//FRAGMENT vbuyy_neq_vbuaa_then_la1
tax
stx $ff
cpy $ff
bne {la1}
//FRAGMENT vdum1=vdum1_plus_vbuaa
clc
adc {m1}
sta {m1}
lda {m1}+1
adc #0
sta {m1}+1
lda {m1}+2
adc #0
sta {m1}+2
lda {m1}+3
adc #0
sta {m1}+3
//FRAGMENT vwum1=vwum1_plus_pwuc1_derefidx_vbuaa
tay
clc
lda {m1}
adc {c1},y
sta {m1}
lda {m1}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT vbum1=vbum1_bor_vbuaa
ora {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_vbuaa
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT pssz1=qssz1_derefidx_vbuyy
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vwum1=vwum1_plus_vbuxx
txa
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
