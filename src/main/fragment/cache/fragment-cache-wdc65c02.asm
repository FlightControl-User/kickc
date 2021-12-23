//KICKC FRAGMENT CACHE 143975912c 143975b29a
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
//FRAGMENT pbuc1_neq_pbuz1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT vwum1=pbuz2_minus_pbuz3
lda {z2}
sec
sbc {z3}
sta {m1}
lda {z2}+1
sbc {z3}+1
sta {m1}+1
//FRAGMENT vwum1=vwuz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT pbum1=pbuc1_plus_vwum2
clc
lda {m2}
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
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
//FRAGMENT vwum1=_deref_pwuc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT 0_neq_vwum1_then_la1
lda {m1}
ora {m1}+1
bne {la1}
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=_inc_vwum1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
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
//FRAGMENT 0_eq_vwum1_then_la1
lda {m1}
ora {m1}+1
beq {la1}
//FRAGMENT vbum1=vbuc1_plus_vbum2
lda #{c1}
clc
adc {m2}
sta {m1}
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
//FRAGMENT pbuz1_derefidx_vbuc1_ge_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y

cmp #{c1}
bcs {la1}
//FRAGMENT pbuz1_derefidx_vbuc1_lt_vbuc2_then_la1
ldy #{c1}
lda ({z1}),y

cmp #{c2}
bcc {la1}
//FRAGMENT pbuz1_derefidx_vbuc1_neq_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y

cmp #{c1}
bne {la1}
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
//FRAGMENT pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_band_vbuc2
ldy #{c1}
lda ({z1}),y
and #{c2}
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
//FRAGMENT vwsm1=vwsm2_plus_pbsz3_derefidx_vbuc1
ldy #{c1}
clc
lda {m2}
adc ({z3}),y
sta {m1}
bcc !+
inc {m1}+1
!:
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
//FRAGMENT _deref_pbuc1=_dec__deref_pbuc1
dec {c1}
//FRAGMENT vwum1_eq_vwum2_then_la1
lda {m1}
cmp {m2}
bne !+
lda {m1}+1
cmp {m2}+1
beq {la1}
!:
//FRAGMENT pwuz1_derefidx_vbuc1=vwum2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT vwum1=vbuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT _deref_pwuc1=vbuc2
lda #0
sta {c1}+1
lda #<{c2}
sta {c1}
//FRAGMENT _deref_pwuc1=vwum1
lda {m1}
sta {c1}
lda {m1}+1
sta {c1}+1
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
//FRAGMENT vbum1=vbum2_plus_vbum3
lda {m2}
clc
adc {m3}
sta {m1}
//FRAGMENT vbum1=vbum2_rol_3
lda {m2}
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
//FRAGMENT vwum1=vwum2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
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
//FRAGMENT pwuz1_derefidx_vbuc1=vwuc2
ldy #{c1}
lda #<{c2}
sta ({z1}),y
iny
lda #>{c2}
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
//FRAGMENT pssz1=pssz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwum1_eq_vwuc1_then_la1
lda {m1}
cmp #<{c1}
bne !+
lda {m1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT pwuz1=pwuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vwum1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {m1}
lda {m2}+1
and #>{c1}
sta {m1}+1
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
//FRAGMENT vbum1=_byte1_vwum2
lda {m2}+1
sta {m1}
//FRAGMENT vbum1=vbum2_ror_2
lda {m2}
lsr
lsr
sta {m1}
//FRAGMENT vwuz1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {z1}
lda {m2}+1
and #>{c1}
sta {z1}+1
//FRAGMENT pbuz1=pbuz2_plus_vwuc1
clc
lda {z2}
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=vbum2_ror_5
lda {m2}
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1_eq_vbuc1_then_la1
lda #{c1}
cmp {m1}
beq {la1}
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
//FRAGMENT vbum1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {m1}
//FRAGMENT 0_neq_vbum1_then_la1
lda {m1}
bne {la1}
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
//FRAGMENT vbum1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_vbum3
lda {m2}
ora {m3}
sta {m1}
//FRAGMENT vbum1_lt_vbum2_then_la1
lda {m1}
cmp {m2}
bcc {la1}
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
//FRAGMENT qssz1_derefidx_vbuc1=pssc2
ldy #{c1}
lda #<{c2}
sta ({z1}),y
iny
lda #>{c2}
sta ({z1}),y
//FRAGMENT vbsm1=vbsm2
lda {m2}
sta {m1}
//FRAGMENT pwsz1_derefidx_vbuc1=pwsz1_derefidx_vbuc1_plus_vbsm2
ldy #{c1}
lda ({z1}),y
clc
adc {m2}
sta ({z1}),y
iny
lda ({z1}),y
adc #0
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbum2
lda {m2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT _deref_pbuc1=_inc__deref_pbuc1
inc {c1}
//FRAGMENT vbum1=vbuc1_plus__deref_pbuc2
lda #{c1}
clc
adc {c2}
sta {m1}
//FRAGMENT pwuz1=pwuc1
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
//FRAGMENT vbum1=vbum2_band_vbuc1
lda #{c1}
and {m2}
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
//FRAGMENT vbum1=vbum2_rol_4
lda {m2}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1_lt_vwum2_then_la1
lda {m2}+1
bne {la1}
lda {m1}
cmp {m2}
bcc {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuc3
lda #{c3}
ldy {c2}
sta {c1},y
//FRAGMENT vwum1=vwum1_plus__deref_pwuc1
clc
lda {c1}
adc {m1}
sta {m1}
lda {c1}+1
adc {m1}+1
sta {m1}+1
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
//FRAGMENT vwum1=vwum2_bor_vwum3
lda {m2}
ora {m3}
sta {m1}
lda {m2}+1
ora {m3}+1
sta {m1}+1
//FRAGMENT _deref_pwuz1_neq_vwuc1_then_la1
ldy #0
lda ({z1}),y
cmp #<{c1}
bne {la1}
iny
lda ({z1}),y
cmp #>{c1}
bne {la1}
//FRAGMENT _deref_pwuz1=vwum2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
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
//FRAGMENT pbuz1=pbuz2_plus_vwum3
lda {m3}
clc
adc {z2}
sta {z1}
lda {m3}+1
adc {z2}+1
sta {z1}+1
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
//FRAGMENT vbum1=vbum2_minus_1
ldx {m2}
dex
stx {m1}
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
//FRAGMENT vwum1_ge_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bne !+
lda {m2}
cmp {m1}
beq {la1}
!:
bcc {la1}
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
//FRAGMENT vbsm1=vbsc1
lda #{c1}
sta {m1}
//FRAGMENT 0_neq_vbsm1_then_la1
lda {m1}
cmp #0
bne {la1}
//FRAGMENT vbum1_eq_0_then_la1
lda {m1}
beq {la1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
//FRAGMENT vwum1=_deref_pwuz2_plus_vwum3
ldy #0
clc
lda ({z2}),y
adc {m3}
sta {m1}
iny
lda ({z2}),y
adc {m3}+1
sta {m1}+1
//FRAGMENT pwuz1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
lda #0
iny
sta ({z1}),y
//FRAGMENT _deref_pwuz1=vbuc1
lda #{c1}
ldy #0
sta ({z1}),y
tya
iny
sta ({z1}),y
//FRAGMENT pwuz1=pwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT _deref_pwuz1=_deref_pwuz2_minus_vwum3
ldy #0
sec
lda ({z2}),y
sbc {m3}
sta ({z1}),y
iny
lda ({z2}),y
sbc {m3}+1
sta ({z1}),y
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
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta ({z1}),y
iny
lda ({z2}),y
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuc1_neq_vwuc2_then_la1
ldy #{c1}
lda ({z1}),y
cmp #<{c2}
bne {la1}
iny
lda ({z1}),y
cmp #>{c2}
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
//FRAGMENT pwsz1_derefidx_vbuc1=vwsc2
ldy #{c1}
lda #<{c2}
sta ({z1}),y
iny
lda #>{c2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbuc1
lda #{c1}
ldy #{c1}
sta ({z1}),y
//FRAGMENT pwsz1_derefidx_vbuc1=vbsc2
NO_SYNTHESIS
//FRAGMENT pwsz1_derefidx_vbuc1=vwuc2
NO_SYNTHESIS
//FRAGMENT vwum1=vwum1_minus_vwum2
lda {m1}
sec
sbc {m2}
sta {m1}
lda {m1}+1
sbc {m2}+1
sta {m1}+1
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
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1_minus_vwum3
ldy #{c1}
sec
lda ({z2}),y
sbc {m3}
sta {m1}
iny
lda ({z2}),y
sbc {m3}+1
sta {m1}+1
//FRAGMENT vbum1_le_vbum2_then_la1
lda {m2}
cmp {m1}
bcs {la1}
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
//FRAGMENT vbum1=vbum2_bor_pbuc1_derefidx_vbum1
lda {m2}
ldy {m1}
ora {c1},y
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum1
ldy {m1}
lda {c1},y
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
//FRAGMENT vwum1=vwum1_plus_vwum2
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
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
//FRAGMENT vwum1=vwum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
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
//FRAGMENT vbum1=vbum1_band_vbuc1
lda #{c1}
and {m1}
sta {m1}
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
//FRAGMENT vwum1=vwum1_rol_3
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vbsm1=vbsm1_minus_vbsm2
lda {m1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vwsm1=vwsm1_plus_vbsc1
clc
lda {m1}
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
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
//FRAGMENT vbum1=vbum1_bor_vbum2
lda {m1}
ora {m2}
sta {m1}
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
//FRAGMENT _deref_pwuz1=_deref_pwuz1_minus_vwum2
ldy #0
lda ({z1}),y
sec
sbc {m2}
sta ({z1}),y
iny
lda ({z1}),y
sbc {m2}+1
sta ({z1}),y
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1_minus_vwum1
ldy #{c1}
sec
lda ({z2}),y
sbc {m1}
sta {m1}
iny
lda ({z2}),y
sbc {m1}+1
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
//FRAGMENT pbum1=pbuc1_plus_vwum1
clc
lda {m1}
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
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
//FRAGMENT vwum1=_deref_pwuz2_plus_vwum1
ldy #0
clc
lda ({z2}),y
adc {m1}
sta {m1}
iny
lda ({z2}),y
adc {m1}+1
sta {m1}+1
//FRAGMENT vbum1=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
sta {m1}
//FRAGMENT 0_lt__deref_pbuc1_then_la1
lda {c1}
cmp #0
bne {la1}
//FRAGMENT 0_neq__deref_pwuz1_then_la1
ldy #0
lda ({z1}),y
iny
ora ({z1}),y
bne {la1}
//FRAGMENT vbsm1=vbsm2_minus_vbsm1
lda {m2}
sec
sbc {m1}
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
//FRAGMENT _deref_pbuc1_lt_vbuc2_then_la1
lda {c1}
cmp #{c2}
bcc {la1}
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
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_bxor_vbuc2
lda #{c2}
ldy #{c1}
eor ({z2}),y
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
//FRAGMENT _deref_pbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pduc1=vduc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
lda #<{c2}>>$10
sta {c1}+2
lda #>{c2}>>$10
sta {c1}+3
//FRAGMENT _deref_pwuz1=_deref_pwuc1
ldy #0
lda {c1}
sta ({z1}),y
iny
lda {c1}+1
sta ({z1}),y
//FRAGMENT _deref_pwuc1_neq_vwuc2_then_la1
lda {c1}+1
cmp #>{c2}
bne {la1}
lda {c1}
cmp #<{c2}
bne {la1}
//FRAGMENT _deref_pwuz1_le_vwum2_then_la1
ldy #1
lda ({z1}),y
cmp {m2}+1
bne !+
dey
lda ({z1}),y
cmp {m2}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwum1_le_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bne !+
lda {m1}
cmp {m2}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwum1_ge_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bcc !+
bne {la1}
lda {m1}
cmp #<{c1}
bcs {la1}
!:
//FRAGMENT vwum1=vwum2_minus_vwuc1
lda {m2}
sec
sbc #<{c1}
sta {m1}
lda {m2}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuz2_plus_vwuc1
ldy #0
clc
lda ({z2}),y
adc #<{c1}
sta {m1}
iny
lda ({z2}),y
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1_minus_vwuc2
ldy #{c1}
lda ({z2}),y
sec
sbc #<{c2}
sta {m1}
iny
lda ({z2}),y
sbc #>{c2}
sta {m1}+1
//FRAGMENT vwum1=vwum1_minus_vwuc1
lda {m1}
sec
sbc #<{c1}
sta {m1}
lda {m1}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vbsm1=vbsc1_minus_vbsm2
lda #{c1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vbsm1=vbsc1_minus_vbsm1
lda #{c1}
sec
sbc {m1}
sta {m1}
//FRAGMENT vwum1_gt_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bcc {la1}
bne !+
lda {m2}
cmp {m1}
bcc {la1}
!:
//FRAGMENT vwum1=vwum1_bxor_vwum2
lda {m1}
eor {m2}
sta {m1}
lda {m1}+1
eor {m2}+1
sta {m1}+1
//FRAGMENT 0_neq__deref_pwuc1_then_la1
lda {c1}
ora {c1}+1
bne {la1}
//FRAGMENT _deref_pwuz1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta ({z1}),y
iny
lda ({z2}),y
sta ({z1}),y
//FRAGMENT _deref_(_deref_qbuz1)=vbuc1
lda #{c1}
pha
ldy #1
lda ({z1}),y
sta $ff
dey
lda ({z1}),y
sta $fe
pla
sta ($fe),y
//FRAGMENT vwsm1=vwsc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwsm1_lt_vwuc1_then_la1
lda {m1}+1
bmi {la1}
cmp #>{c1}
bcc {la1}
bne !+
lda {m1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vwsm1_lt_vwsc1_then_la1
lda {m1}
cmp #<{c1}
lda {m1}+1
sbc #>{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vwsm1=vwsm2_rol_1
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
//FRAGMENT pwuz1=pwuc1_plus_vwsm2
clc
lda {m2}
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwsm1=_inc_vwsm1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vwum1=vwum2_ror_8
lda {m2}+1
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol_1
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
//FRAGMENT pwuz1=pwuc1_plus_vwum2
clc
lda {m2}
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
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
//FRAGMENT vwum1=vwum1_rol_1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum1_ror_8
lda {m1}+1
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2
lda {c1}
ora {c2}
sta {c1}
//FRAGMENT vbsm1=pbsc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
//FRAGMENT vbum1_neq_0_then_la1
lda {m1}
bne {la1}
//FRAGMENT pbuz1=pbuc1_plus_vwum2
clc
lda {m2}
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbsm1=vbsm1_minus_1
dec {m1}
//FRAGMENT vbum1=vbum1_ror_1
lsr {m1}
//FRAGMENT vwum1=vwum2_ror_2
lda {m2}+1
lsr
sta {m1}+1
lda {m2}
ror
sta {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vbsm1=vbsm1_minus_2
dec {m1}
dec {m1}
//FRAGMENT vwum1=vwum2_ror_1
lda {m2}+1
lsr
sta {m1}+1
lda {m2}
ror
sta {m1}
//FRAGMENT vbsm1=vbsm1_minus_vbsc1
lda {m1}
sec
sbc #{c1}
sta {m1}
//FRAGMENT vwum1=vwum2_rol_2
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT pduz1=pduc1_plus_vwum2
clc
lda {m2}
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT _deref_pduz1=vdum2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
iny
lda {m2}+2
sta ({z1}),y
iny
lda {m2}+3
sta ({z1}),y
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
//FRAGMENT vwuz1=_lo_vdum2
lda {m2}
sta {z1}
lda {m2}+1
sta {z1}+1
//FRAGMENT _deref_pbuc1_neq_pbuc2_derefidx_vbum1_then_la1
lda {c1}
ldy {m1}
cmp {c2},y
bne {la1}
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
//FRAGMENT vbum1=_byte0_vwuz2
lda {z2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwuz2
lda {z2}+1
sta {m1}
//FRAGMENT vdum1_lt_vdum2_then_la1
lda {m1}+3
cmp {m2}+3
bcc {la1}
bne !+
lda {m1}+2
cmp {m2}+2
bcc {la1}
bne !+
lda {m1}+1
cmp {m2}+1
bcc {la1}
bne !+
lda {m1}
cmp {m2}
bcc {la1}
!:
//FRAGMENT vdum1=_inc_vdum1
inc {m1}
bne !+
inc {m1}+1
bne !+
inc {m1}+2
bne !+
inc {m1}+3
!:
//FRAGMENT vbum1=_byte_vdum2
lda {m2}
sta {m1}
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
//FRAGMENT vdum1_ge_vdum2_then_la1
lda {m1}+3
cmp {m2}+3
bcc !+
bne {la1}
lda {m1}+2
cmp {m2}+2
bcc !+
bne {la1}
lda {m1}+1
cmp {m2}+1
bcc !+
bne {la1}
lda {m1}
cmp {m2}
bcs {la1}
!:
//FRAGMENT vdum1=vdum1_minus_vdum2
lda {m1}
sec
sbc {m2}
sta {m1}
lda {m1}+1
sbc {m2}+1
sta {m1}+1
lda {m1}+2
sbc {m2}+2
sta {m1}+2
lda {m1}+3
sbc {m2}+3
sta {m1}+3
//FRAGMENT vduz1=vduc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
lda #<{c1}>>$10
sta {z1}+2
lda #>{c1}>>$10
sta {z1}+3
//FRAGMENT vbuz1=vbuc1
lda #{c1}
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1
lda {c1}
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
//FRAGMENT vwuz1=vbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT 0_eq_vbuz1_then_la1
lda {z1}
beq {la1}
//FRAGMENT vwuz1=vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=_inc_vbuz1
inc {z1}
//FRAGMENT vbuz1_lt_vbuc1_then_la1
lda {z1}
cmp #{c1}
bcc {la1}
//FRAGMENT vwuz1=_inc_vwuz1
inc {z1}
bne !+
inc {z1}+1
!:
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
//FRAGMENT _deref_pbuc1=vbuz1
lda {z1}
sta {c1}
//FRAGMENT _deref_pwuc1=vwuz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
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
//FRAGMENT vbuz1=vbuz2_rol_1
lda {z2}
asl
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
//FRAGMENT pbuc1_derefidx_vbuz1=vbuz2
lda {z2}
ldy {z1}
sta {c1},y
//FRAGMENT pbuz1=qbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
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
ldy {c1}
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
cpy #0
beq !e+
!:
asl {z1}
rol {z1}+1
dey
bne !-
!e:
//FRAGMENT vbuz1=_deref_pbuc1_rol_1
lda {c1}
asl
sta {z1}
//FRAGMENT pwuc1_derefidx_vbuz1=vwuz2
ldy {z1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT vwuz1_lt_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vwuz1_eq_vbuc1_then_la1
lda #{c1}
cmp {z1}
bne !+
lda {z1}+1
bne !+
jmp {la1}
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
//FRAGMENT vwuz1=_lo_vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=_hi_vduz2
lda {z2}+2
sta {z1}
lda {z2}+3
sta {z1}+1
//FRAGMENT pbuc1_derefidx_vbuz1=_byte_vwuz2
ldy {z1}
lda {z2}
sta {c1},y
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
//FRAGMENT vbuz1=_hi_vwuz2
lda {z2}+1
sta {z1}
//FRAGMENT vbuz1=vbuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1_eq_vbuc1_then_la1
lda #{c1}
cmp {z1}
beq {la1}
//FRAGMENT vbuz1_neq_vbuc1_then_la1
lda #{c1}
cmp {z1}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuz1=vbuc2
lda #{c2}
ldy {z1}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT vwuz1=_deref_pwuc1
lda {c1}
sta {z1}
lda {c1}+1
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
//FRAGMENT vbuz1=_lo_vwuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {z1}
//FRAGMENT vwuz1=vwuz1_plus__deref_pwuc1
clc
lda {c1}
adc {z1}
sta {z1}
lda {c1}+1
adc {z1}+1
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {z1}
//FRAGMENT 0_neq_vbuz1_then_la1
lda {z1}
bne {la1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
//FRAGMENT vbsz1=pbsc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
//FRAGMENT vbuz1_neq_0_then_la1
lda {z1}
bne {la1}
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
clc
lda {z2}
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
clc
lda {z2}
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
//FRAGMENT vbuz1=vbuz1_ror_4
lda {z1}
lsr
lsr
lsr
lsr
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
//FRAGMENT vduz1=vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
lda {z2}+2
sta {z1}+2
lda {z2}+3
sta {z1}+3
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
clc
lda {z2}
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
//FRAGMENT vwuz1_lt_vwuz2_then_la1
lda {z1}+1
cmp {z2}+1
bcc {la1}
bne !+
lda {z1}
cmp {z2}
bcc {la1}
!:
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
//FRAGMENT vbuz1=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
sta {z1}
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
lda {z1}
clc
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
//FRAGMENT vduz1=vduz1_rol_1
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
//FRAGMENT vbuz1=_byte0_vwuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_byte1_vwuz2
lda {z2}+1
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuc1
lda #{c1}
ora {z2}
sta {z1}
//FRAGMENT vduz1_lt_vduz2_then_la1
lda {z1}+3
cmp {z2}+3
bcc {la1}
bne !+
lda {z1}+2
cmp {z2}+2
bcc {la1}
bne !+
lda {z1}+1
cmp {z2}+1
bcc {la1}
bne !+
lda {z1}
cmp {z2}
bcc {la1}
!:
//FRAGMENT vduz1=_inc_vduz1
inc {z1}
bne !+
inc {z1}+1
bne !+
inc {z1}+2
bne !+
inc {z1}+3
!:
//FRAGMENT vwuz1=vwuz1_plus_vwuz2
lda {z1}
clc
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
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
clc
lda {c1}
adc {z2}
sta {z1}
lda {c1}+1
adc {z2}+1
sta {z1}+1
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
//FRAGMENT vbuz1=_byte2_vduz2
lda {z2}+2
sta {z1}
//FRAGMENT vwuz1=_word0_vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=_bnot__deref_pbuz2
ldy #0
lda ({z2}),y
eor #$ff
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_band_vbuz2
lda {c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1_le_vbuz2_then_la1
lda {z2}
cmp {z1}
bcs {la1}
//FRAGMENT vbuz1=vbuz2_minus_1
ldx {z2}
dex
stx {z1}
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
clc
lda {c1}
adc {z2}
sta {z1}
lda {c1}+1
adc {z2}+1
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
//FRAGMENT vbuz1=_lo_pbuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_hi_pbuz2
lda {z2}+1
sta {z1}
//FRAGMENT vwuz1_lt__deref_pbuc1_then_la1
ldy {c1}
lda {z1}+1
bne !+
sty $ff
lda {z1}
cmp $ff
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
//FRAGMENT vwuz1=vwuz1_bxor_vwuz2
lda {z1}
eor {z2}
sta {z1}
lda {z1}+1
eor {z2}+1
sta {z1}+1
//FRAGMENT pbuz1=pbuc1_plus_vwuz1
clc
lda {z1}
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
//FRAGMENT vbuz1=vbuz1_ror_6
lda {z1}
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vwuz1=vwuz1_rol__deref_pbuc1
ldy {c1}
cpy #0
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
//FRAGMENT pwuz1=pwuc1_plus_vwuz1
clc
lda {z1}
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
clc
lda {z1}
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_plus_pwuc1_derefidx_vbuz2
ldy {z2}
clc
lda {z1}
adc {c1},y
sta {z1}
lda {z1}+1
adc {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuc1_band_vbuz1
lda {c1}
and {z1}
sta {z1}
//FRAGMENT vwuz1=_deref_pwuc1_plus_vwuz1
clc
lda {c1}
adc {z1}
sta {z1}
lda {c1}+1
adc {z1}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_plus_vbuz2
lda {z2}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbuz1=vbuz1_rol_4
lda {z1}
asl
asl
asl
asl
sta {z1}
//FRAGMENT vwuz1=_word_vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwum1=_word_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vdum1=vdum2_rol_3
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
lda {m2}+2
rol
sta {m1}+2
lda {m2}+3
rol
sta {m1}+3
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
//FRAGMENT vdum1=vwum2_dword_vwum3
lda {m2}
sta {m1}+2
lda {m2}+1
sta {m1}+3
lda {m3}
sta {m1}
lda {m3}+1
sta {m1}+1
//FRAGMENT vdum1=_dword__deref_pwuz2
ldy #0
sty {m1}+2
sty {m1}+3
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vdum1=_deref_pduz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
iny
lda ({z2}),y
sta {m1}+2
iny
lda ({z2}),y
sta {m1}+3
//FRAGMENT vdum1=vdum2_plus_vdum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
lda {m2}+2
adc {m3}+2
sta {m1}+2
lda {m2}+3
adc {m3}+3
sta {m1}+3
//FRAGMENT vbum1=_byte2_vdum2
lda {m2}+2
sta {m1}
//FRAGMENT vwum1=_word0_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vbum1=_bnot__deref_pbuz2
ldy #0
lda ({z2}),y
eor #$ff
sta {m1}
//FRAGMENT vbum1=_deref_pbuc1_band_vbum2
lda {c1}
and {m2}
sta {m1}
//FRAGMENT vwum1=vwum1_bor_vbuc1
lda #{c1}
ora {m1}
sta {m1}
//FRAGMENT vdum1=vdum1_rol_3
ldy #3
!:
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
dey
bne !-
//FRAGMENT vwum1=vwum1_rol_2
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vbum1=_deref_pbuc1_band_vbum1
lda {c1}
and {m1}
sta {m1}
//FRAGMENT vwum1=vwuc1_minus_vwum2
sec
lda #<{c1}
sbc {m2}
sta {m1}
lda #>{c1}
sbc {m2}+1
sta {m1}+1 
//FRAGMENT vwum1=_dec_vwum1
lda {m1}
bne !+
dec {m1}+1
!:
dec {m1}
//FRAGMENT vwum1=vwuc1_minus_vwum1
sec
lda #<{c1}
sbc {m1}
sta {m1}
lda #>{c1}
sbc {m1}+1
sta {m1}+1
//FRAGMENT vwum1=vbuc1_minus_vwum2
NO_SYNTHESIS
//FRAGMENT vwum1=vbuc1_minus_vwum1
NO_SYNTHESIS
//FRAGMENT vwum1_le_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bne !+
lda {m1}
cmp #<{c1}
!:
bcc {la1}
beq {la1}
//FRAGMENT vbum1=vbum1_rol_vbum2
lda {m1}
ldy {m2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {m1}
//FRAGMENT vwum1_lt_vbuc1_then_la1
lda {m1}+1
bne !+
lda {m1}
cmp #{c1}
bcc {la1}
!:
//FRAGMENT vwum1=vwum2_bor_vwuc1
lda {m2}
ora #<{c1}
sta {m1}
lda {m2}+1
ora #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum1_bor_vwuc1
lda {m1}
ora #<{c1}
sta {m1}
lda {m1}+1
ora #>{c1}
sta {m1}+1
//FRAGMENT vwsm1_lt_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT _deref_pwuz1_neq_vwum2_then_la1
ldy #0
lda ({z1}),y
cmp {m2}
bne {la1}
iny
lda ({z1}),y
cmp {m2}+1
bne {la1}
//FRAGMENT qbuz1=qbuc1_plus_vwum2
lda #<{c1}
clc
adc {m2}
sta {z1}
lda #>{c1}
adc {m2}+1
sta {z1}+1
//FRAGMENT pbuz1=_deref_qbuz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT pbuz1=_deref_qbuz1
ldy #0
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vwum1=vwum2_bor_vwum1
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_vwum1
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT _deref_pwuc1=_inc__deref_pwuc1
inc {c1}
bne !+
inc {c1}+1
!:
