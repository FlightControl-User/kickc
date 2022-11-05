//KICKC FRAGMENT CACHE 13e1689922 13e168c2c4
//FRAGMENT vbuz1=vbuc1
lda #{c1}
sta {z1}
//FRAGMENT vbum1=vbuc1
lda #{c1}
sta {m1}
//FRAGMENT vwum1=vwum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vbum1=_byte1_vwum2
lda {m2}+1
sta {m1}
//FRAGMENT _deref_pbuc1=vbum1
lda {m1}
sta {c1}
//FRAGMENT vbum1=_byte0_vwum2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_deref_pbuc1
lda {c1}
sta {m1}
//FRAGMENT _deref_pbuc1=vbuc2
lda #{c2}
sta {c1}
//FRAGMENT vbum1=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
sta {m1}
//FRAGMENT vbum1_eq_vbuc1_then_la1
lda #{c1}
cmp {m1}
beq {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {c1}
//FRAGMENT vbum1=_byte0__deref_pwuc1
lda {c1}
sta {m1}
//FRAGMENT vbum1=_byte1__deref_pwuc1
lda {c1}+1
sta {m1}
//FRAGMENT vbum1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {m1}
//FRAGMENT _deref_pbuc1=_deref_pbuc2
lda {c2}
sta {c1}
//FRAGMENT 0_eq_pbuc1_derefidx_(_deref_pbuc2)_then_la1
ldy {c2}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT _deref_pbuc1_ge__deref_pbuc2_then_la1
lda {c1}
cmp {c2}
bcs {la1}
//FRAGMENT _deref_pbuc1=_inc__deref_pbuc1
inc {c1}
//FRAGMENT _deref_pwuc1=_inc__deref_pwuc1
inc {c1}
bne !+
inc {c1}+1
!:
//FRAGMENT vwum1=vwuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwum1_lt_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {m1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vbum1=vwum2
lda {m2}
sta {m1}
//FRAGMENT vwum1=_inc_vwum1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vbum1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_vbuc1
lda #{c1}
ora {m2}
sta {m1}
//FRAGMENT vwum1=vbum2_word_vbum3
lda {m2}
sta {m1}+1
lda {m3}
sta {m1}
//FRAGMENT vbum1_ge__deref_pbuc1_then_la1
lda {m1}
cmp {c1}
bcs {la1}
//FRAGMENT vbum1=vbum2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_deref_pbuc1_rol_1
lda {c1}
asl
sta {m1}
//FRAGMENT vbum1=vbum2_rol_1
lda {m2}
asl
sta {m1}
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_plus_vbum3
lda {m3}
ldy {m2}
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT _deref_pwuc1=vwum1
lda {m1}
sta {c1}
lda {m1}+1
sta {c1}+1
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1}
lda {c2}+1,y
sta {c1}+1
//FRAGMENT pvoz1=pvoc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwum1=vbuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT vbum1=_dec_vbum1
dec {m1}
//FRAGMENT 0_neq_vbum1_then_la1
lda {m1}
bne {la1}
//FRAGMENT vwum1=vwum1_plus__deref_pwuc1
clc
lda {m1}
adc {c1}
sta {m1}
lda {m1}+1
adc {c1}+1
sta {m1}+1
//FRAGMENT _deref_pwuc1=_deref_pwuc2
lda {c2}
sta {c1}
lda {c2}+1
sta {c1}+1
//FRAGMENT vwum1=vwum2_rol_7
lda {m2}+1
lsr
lda {m2}
ror
sta {m1}+1
lda #0
ror
sta {m1}
//FRAGMENT vwum1=vwum1_bxor_vwum2
lda {m1}
eor {m2}
sta {m1}
lda {m1}+1
eor {m2}+1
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
//FRAGMENT pbuz1=pbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwum1=vbum2
lda {m2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbum1=vbum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
//FRAGMENT pwuc1_derefidx_vbum1_neq_vwuc2_then_la1
ldy {m1}
lda {c1}+1,y
cmp #>{c2}
bne {la1}
lda {c1},y
cmp #<{c2}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbum1_neq_vbum2_then_la1
ldy {m1}
lda {c1}+1,y
cmp {m2}+1
bne {la1}
lda {c1},y
cmp {m2}
bne {la1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1=vbum2
lda {m2}
ldy {m1}
sta {c1},y
//FRAGMENT vbum1_neq_vbum2_then_la1
lda {m1}
cmp {m2}
bne {la1}
//FRAGMENT vbum1=vbum2_ror_7
lda {m2}
rol
rol
and #$01
sta {m1}
//FRAGMENT vwum1=vbum2_word_vbuc1
lda #{c1}
ldy {m2}
sty {m1}+1
sta {m1}
//FRAGMENT vbum1=vbum2_ror_4
lda {m2}
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1}
//FRAGMENT vbum1=vbum2_ror_6
lda {m2}
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbom1=vbum2_eq_vbuc1
lda {m2}
eor #{c1}
beq !+
lda #1
!:
eor #1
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
//FRAGMENT vbum1=vbum2_minus_1
ldx {m2}
dex
stx {m1}
//FRAGMENT vbuz1_lt__deref_pbuc1_then_la1
lda {z1}
cmp {c1}
bcc {la1}
//FRAGMENT vbum1=vbuz2_rol_1
lda {z2}
asl
sta {m1}
//FRAGMENT pwuc1_derefidx_vbum1=vwum2
ldy {m1}
lda {m2}
sta {c1},y
lda {m2}+1
sta {c1}+1,y
//FRAGMENT vbuz1=_inc_vbuz1
inc {z1}
//FRAGMENT _deref_pbuc1_le__deref_pbuc2_then_la1
lda {c2}
cmp {c1}
bcs {la1}
//FRAGMENT 0_neq_pbuc1_derefidx_(_deref_pbuc2)_then_la1
ldy {c2}
lda {c1},y
cmp #0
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
//FRAGMENT pbuz1=pbuz2
lda {z2}
sta {z1}
lda {z2}+1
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
//FRAGMENT pbuz1=_inc_pbuz1
inc {z1}
bne !+
inc {z1}+1
!:
//FRAGMENT vbum1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {m1}
//FRAGMENT _stackpushbyte_=vbum1
lda {m1}
pha
//FRAGMENT call_vprc1
jsr {c1}
//FRAGMENT _stackpullpadding_1
pla
//FRAGMENT pwuc1_derefidx_vbum1_eq_vwuc2_then_la1
ldy {m1}
lda {c1},y
cmp #<{c2}
bne !+
lda {c1}+1,y
cmp #>{c2}
beq {la1}
!:
//FRAGMENT vbum1_neq_vbuc1_then_la1
lda #{c1}
cmp {m1}
bne {la1}
//FRAGMENT vbum1=_inc_vbum1
inc {m1}
//FRAGMENT vbum1=vbum2_rol_3
lda {m2}
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=vbum2_plus_2
lda {m2}
clc
adc #2
sta {m1}
//FRAGMENT pwuc1_derefidx_vbum1_neq_vwum2_then_la1
ldy {m1}
lda {m2}+1
cmp {c1}+1,y
bne {la1}
lda {m2}
cmp {c1},y
bne {la1}
//FRAGMENT pwuc1_derefidx_vbum1=vwuc2
ldy {m1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbum1_eq_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp {m1}
beq {la1}
//FRAGMENT vbum1=_deref_pbuc1_plus_1
lda {c1}
inc
sta {m1}
//FRAGMENT vbum1_le__deref_pbuc1_then_la1
lda {c1}
cmp {m1}
bcs {la1}
//FRAGMENT vbum1=vbum2_plus_1
lda {m2}
inc
sta {m1}
//FRAGMENT vwum1=pwuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vbuz1=_deref_pbuc1
lda {c1}
sta {z1}
//FRAGMENT vbuz1=_dec_vbuz1
dec {z1}
//FRAGMENT 0_neq_vbuz1_then_la1
lda {z1}
bne {la1}
//FRAGMENT vbum1_lt_vbuc1_then_la1
lda {m1}
cmp #{c1}
bcc {la1}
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
//FRAGMENT vbum1_ge_vbum2_then_la1
lda {m1}
cmp {m2}
bcs {la1}
//FRAGMENT 0_eq_vbum1_then_la1
lda {m1}
beq {la1}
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
//FRAGMENT vbum1_lt_vbum2_then_la1
lda {m1}
cmp {m2}
bcc {la1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum1
ldy {m1}
lda {c1},y
sta {m1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {c1}
//FRAGMENT vbum1=_dec_vbum2
ldy {m2}
dey
sty {m1}
//FRAGMENT vbum1=vbum1_minus_vbum2
lda {m1}
sec
sbc {m2}
sta {m1}
//FRAGMENT 0_neq__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
cmp #0
bne {la1}
//FRAGMENT vbum1=vbuz2
lda {z2}
sta {m1}
//FRAGMENT pwuz1=pwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbum1=_byte_vwum2
lda {m2}
sta {m1}
//FRAGMENT vwum1=pwuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1_ge_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bne !+
lda {m2}
cmp {m1}
beq {la1}
!:
bcc {la1}
//FRAGMENT vbuz1=vbum2
lda {m2}
sta {z1}
//FRAGMENT vwum1=vwum1_minus_vwum2
lda {m1}
sec
sbc {m2}
sta {m1}
lda {m1}+1
sbc {m2}+1
sta {m1}+1
//FRAGMENT vbum1=vbum1_rol_1
asl {m1}
//FRAGMENT vbum1=vbum1_band_vbuc1
lda #{c1}
and {m1}
sta {m1}
//FRAGMENT vbsm1=vbsm2_minus_vbsm1
lda {m2}
sec
sbc {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
sta {m1}
//FRAGMENT vbom1=vbum1_eq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
eor #1
sta {m1}
//FRAGMENT vbum1=vbum1_ror_4
lda {m1}
lsr
lsr
lsr
lsr
sta {m1}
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
//FRAGMENT vbum1=vbum1_rol_3
lda {m1}
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=vbum1_plus_2
lda {m1}
clc
adc #2
sta {m1}
//FRAGMENT vbum1=vbum1_ror_6
lda {m1}
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbum1=vbum1_minus_1
dec {m1}
//FRAGMENT isr_rom_sys_cx16_entry

//FRAGMENT isr_rom_sys_cx16_exit
jmp (isr_vsync)
//FRAGMENT vdum1=vwuc1
NO_SYNTHESIS
//FRAGMENT vdum1=vwsc1
NO_SYNTHESIS
//FRAGMENT vdum1=vduc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
lda #<{c1}>>$10
sta {m1}+2
lda #>{c1}>>$10
sta {m1}+3
//FRAGMENT pssz1=pssc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT pssz1=_deref_qssc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT _deref_pwuc1=vbuc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT _deref_pbuz1=vbum2
lda {m2}
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuc1=_dec__deref_pbuc1
dec {c1}
//FRAGMENT 0_neq__deref_pbuc1_then_la1
lda {c1}
bne {la1}
//FRAGMENT vwum1=_deref_pwuc1_minus_vbuc2
sec
lda {c1}
sbc #{c2}
sta {m1}
lda {c1}+1
sbc #0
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
//FRAGMENT vwum1=vwum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbum1=vbum2_ror_2
lda {m2}
lsr
lsr
sta {m1}
//FRAGMENT _deref_pwuc1=_dec__deref_pwuc1
lda {c1}
bne !+
dec {c1}+1
!:
dec {c1}
//FRAGMENT vwsz1=vwsc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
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
//FRAGMENT _deref_pwuc1_ge__deref_pbuc2_then_la1
lda {c1}+1
bne {la1}
lda {c1}
cmp {c2}
bcs {la1}
!:
//FRAGMENT _deref_pwuc1_lt__deref_pwuc2_then_la1
lda {c1}+1
cmp {c2}+1
bcc {la1}
bne !+
lda {c1}
cmp {c2}
bcc {la1}
!:
//FRAGMENT vwum1=_deref_pwuc1_rol_2
lda {c1}
asl
sta {m1}
lda {c1}+1
rol
sta {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum2_plus__deref_pwuc1
lda {m2}
clc
adc {c1}
sta {m1}
lda {m2}+1
adc {c1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol_1
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
//FRAGMENT pssz1=pssz2_plus_vwum3
lda {m3}
clc
adc {z2}
sta {z1}
lda {m3}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT _deref_pssc1=_deref_pssz1_memcpy_vbuc2
ldx #{c2}
ldy #0
!:
lda ({z1}),y
sta {c1},y
iny
dex
bne !-
//FRAGMENT _deref_pwuc1=_deref_pbuc2
lda {c2}
sta {c1}
lda #0
sta {c1}+1
//FRAGMENT 0_eq__deref_pbuc1_then_la1
lda {c1}
beq {la1}
//FRAGMENT pssz1=qssz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT pssz1=_deref_qssz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT 0_eq_pbuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT vwum1_lt__deref_pwuc1_then_la1
lda {m1}+1
cmp {c1}+1
bcc {la1}
bne !+
lda {m1}
cmp {c1}
bcc {la1}
!:
//FRAGMENT pbuc1_derefidx_vbum1=vbuc2
lda #{c2}
ldy {m1}
sta {c1},y
//FRAGMENT qssz1=qssz2_plus_1
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT qssz1=qssz2_plus_vwum3
lda {z2}
clc
adc {m3}
sta {z1}
lda {z2}+1
adc {m3}+1
sta {z1}+1
//FRAGMENT vwum1=vwum2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
//FRAGMENT pbuz1=pbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vwum1=_word__deref_pbuz2
ldy #0
lda ({z2}),y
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
//FRAGMENT vwum1=_deref_pwuc1_plus_1
clc
lda {c1}
adc #1
sta {m1}
lda {c1}+1
adc #0
sta {m1}+1
//FRAGMENT vbum1=vwum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
//FRAGMENT _deref_pwuc1=vbum1
lda {m1}
sta {c1}
lda #0
sta {c1}+1
//FRAGMENT vbum1=_deref_pwuc1
lda {c1}
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1=_dec_pbuc1_derefidx_vbum1
ldx {m1}
dec {c1},x
//FRAGMENT 0_neq_pbuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT pwsc1_derefidx_vbum1=pwsc1_derefidx_vbum1_plus_pbsc2_derefidx_vbum2
ldx {m1}
ldy {m2}
lda {c2},y
sta $ff
clc
adc {c1},x
sta {c1},x
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,x
sta {c1}+1,x
//FRAGMENT pbuc1_derefidx_vbum1=pbuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_minus_vbuc2
ldy {m1}
lda {c1},y
sec
sbc #{c2}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1_le_0_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT _deref_pwsc1_ge__deref_pwsc2_then_la1
lda {c1}
cmp {c2}
lda {c1}+1
sbc {c2}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_minus_1
ldy {m1}
lda {c1},y
sec
sbc #1
sta {c1},y
//FRAGMENT _deref_pwsc1_le__deref_pwsc2_then_la1
lda {c2}
cmp {c1}
lda {c2}+1
sbc {c1}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT pbuc1_derefidx_vbum1_ge_vbuc2_then_la1
ldy {m1}
lda {c1},y
cmp #{c2}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_1
ldy {m1}
lda {c1},y
inc
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1_neq_vbuc2_then_la1
lda #{c2}
ldy {m1}
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbum1_lt_vbuc2_then_la1
ldy {m1}
lda {c1},y
cmp #{c2}
bcc {la1}
//FRAGMENT pbuc1_derefidx_vbum1=_inc_pbuc1_derefidx_vbum1
ldx {m1}
inc {c1},x
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_band_vbuc2
lda #{c2}
ldy {m1}
and {c1},y
sta {c1},y
//FRAGMENT _deref_pbuc1_neq_vbuc2_then_la1
lda #{c2}
cmp {c1}
bne {la1}
//FRAGMENT vdum1=_deref_pwuc1_dword_vbuc2
lda {c1}
sta {m1}+2
lda {c1}+1
sta {m1}+3
lda #{c2}
sta {m1}
lda #0
sta {m1}+1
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
//FRAGMENT vwum1=_word1_pduc1_derefidx_vbum2
ldy {m2}
lda {c1}+2,y
sta {m1}
lda {c1}+3,y
sta {m1}+1
//FRAGMENT vwsm1=vwsm2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vwsm1_le_vwsc1_then_la1
lda #<{c1}
cmp {m1}
lda #>{c1}
sbc {m1}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT vwsm1=vwsc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwsm1_ge_0_then_la1
lda {m1}+1
bpl {la1}
//FRAGMENT vwsm1=vbsc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum2_ror_2
lda {m2}+1
lsr
sta {m1}+1
lda {m2}
ror
sta {m1}
lsr {m1}+1
ror {m1}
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
//FRAGMENT vbum1=_byte0_vwsm2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwsm2
lda {m2}+1
sta {m1}
//FRAGMENT vwsm1=vwsm2_plus_vbsc1
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT pduc1_derefidx_vbum1=pduc1_derefidx_vbum1_plus_pduc2_derefidx_vbum1
ldy {m1}
lda {c1},y
clc
adc {c2},y
sta {c1},y
lda {c1}+1,y
adc {c2}+1,y
sta {c1}+1,y
lda {c1}+2,y
adc {c2}+2,y
sta {c1}+2,y
lda {c1}+3,y
adc {c2}+3,y
sta {c1}+3,y
//FRAGMENT vwsm1_le_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT vwsm1_gt_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT vwsm1_gt_vwsc1_then_la1
lda #<{c1}
cmp {m1}
lda #>{c1}
sbc {m1}+1
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vwsm1_ge_vwsc1_then_la1
lda {m1}
cmp #<{c1}
lda {m1}+1
sbc #>{c1}
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT vwsm1_lt_vwsc1_then_la1
lda {m1}
cmp #<{c1}
lda {m1}+1
sbc #>{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbum1=pbuc1_derefidx_(pbuc2_derefidx_vbum2)
ldx {m2}
ldy {c2},x
ldx {c1},y
stx {m1}
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_pbsc2_derefidx_vbum1
ldx {m1}
lda {c1},x
ldy {c2},x
sty $ff
clc
adc $ff
sta {c1},x
//FRAGMENT 0_eq_pbsc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbsc1_derefidx_vbum1_le_0_then_la1
ldy {m1}
lda {c1},y
cmp #1
bmi {la1}
//FRAGMENT pbuc1_derefidx_vbum1_lt_pbuc2_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp {c2},y
bcc {la1}
//FRAGMENT pbsc1_derefidx_vbum1_ge_0_then_la1
ldy {m1}
lda {c1},y
cmp #0
bpl {la1}
//FRAGMENT pbuc1_derefidx_vbum1_gt_pbuc2_derefidx_vbum1_then_la1
ldy {m1}
lda {c2},y
cmp {c1},y
bcc {la1}
//FRAGMENT pbsc1_derefidx_vbum1=vbsc2
lda #{c2}
ldy {m1}
sta {c1},y
//FRAGMENT vwsm1=vwsm2_ror_2
lda {m2}+1
cmp #$80
ror
sta {m1}+1
lda {m2}
ror
sta {m1}
lda {m1}+1
cmp #$80
ror {m1}+1
ror {m1}
//FRAGMENT vbum1=vbuc1_bor_vbum2
lda #{c1}
ora {m2}
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1_eq_vbuc2_then_la1
ldy {m1}
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT 0_eq_pwuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
ora {c1}+1,y
beq {la1}
//FRAGMENT pwuc1_derefidx_vbum1=_dec_pwuc1_derefidx_vbum1
ldx {m1}
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
//FRAGMENT vwsm1=pwsc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_rol_vbum2
ldy {m2}
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vdum1=_dword_vwsm2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
ora #$7f
bmi !+
lda #0
!:
sta {m1}+2
sta {m1}+3
//FRAGMENT vdum1=vdum2_rol_8
lda #0
sta {m1}
lda {m2}
sta {m1}+1
lda {m2}+1
sta {m1}+2
lda {m2}+2
sta {m1}+3
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_pbuc2_derefidx_vbum1
ldy {m1}
lda {c1},y
clc
adc {c2},y
sta {c1},y
//FRAGMENT vwsm1_lt_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT pssz1=qssc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT pvoz1=qvoz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_vbuc2
lda #{c2}
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT vbsm1=_deref_pbsz2
ldy #0
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT vwum1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vbsm1=pbsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT vwsm1_le_0_then_la1
lda {m1}+1
bmi {la1}
bne !+
lda {m1}
beq {la1}
!:
//FRAGMENT vbum1_ge_vbuc1_then_la1
lda {m1}
cmp #{c1}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbum1_eq_0_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbum1_le_pbuc2_derefidx_vbum1_then_la1
ldy {m1}
lda {c2},y
cmp {c1},y
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbum1_ge_pbuc2_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp {c2},y
bcs {la1}
//FRAGMENT vbum1=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
//FRAGMENT vbum1_eq_0_then_la1
lda {m1}
beq {la1}
//FRAGMENT vbum1=vbum2_rol_4
lda {m2}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vwum1=vwum2_plus_pbuc1_derefidx_vbum3
ldy {m3}
lda {c1},y
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vbum1_eq_vbum2_then_la1
lda {m1}
cmp {m2}
beq {la1}
//FRAGMENT vwum1_gt_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bcc {la1}
bne !+
lda {m2}
cmp {m1}
bcc {la1}
!:
//FRAGMENT vwum1_lt_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bcc {la1}
bne !+
lda {m1}
cmp {m2}
bcc {la1}
!:
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_vbum2
lda {m2}
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT vbum1_neq_0_then_la1
lda {m1}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbum1_neq_vbum2_then_la1
lda {m2}
ldy {m1}
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbum1
lda {m1}
ldy {c2}
sta {c1},y
//FRAGMENT _deref_pwuc1=vwuc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT pvoz1=pvoz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT 0_eq__deref_pwuc1_then_la1
lda {c1}
ora {c1}+1
beq {la1}
//FRAGMENT pwuz1_derefidx_vbuc1=vwum2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT vdum1=vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda {m2}+2
sta {m1}+2
lda {m2}+3
sta {m1}+3
//FRAGMENT pduz1_derefidx_vbuc1=vdum2
ldy #{c1}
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
//FRAGMENT pwuz1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
lda #0
iny
sta ({z1}),y
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT qssc1_derefidx_vbum1=pssz2
ldy {m1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbum1=vbuc2
lda #{c2}
ldy {m1}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT vwum1=vwum2_minus_pwuc1_derefidx_vbum3
ldy {m3}
lda {m2}
sec
sbc {c1},y
sta {m1}
lda {m2}+1
sbc {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_minus_pwuc2_derefidx_vbum2
ldy {m2}
lda {c1},y
sec
sbc {c2},y
sta {m1}
lda {c1}+1,y
sbc {c2}+1,y
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbum1=vbum1
ldy {m1}
tya
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbum1=_inc_pwuc1_derefidx_vbum1
ldx {m1}
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT _deref_qssc1=pssc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT pssz1=pssc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT _deref_pbuc1=_deref_pbuc1
lda {c1}
sta {c1}
//FRAGMENT vbum1=vbum2_plus_vbum3
lda {m2}
clc
adc {m3}
sta {m1}
//FRAGMENT pssz1=pssz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT _deref_qprc1=pprc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT vbum1=vbum2_ror_1
lda {m2}
lsr
sta {m1}
//FRAGMENT vbum1=vbum2_ror_3
lda {m2}
lsr
lsr
lsr
sta {m1}
//FRAGMENT _deref_pbuc1_ge_vbuc2_then_la1
lda {c1}
cmp #{c2}
bcs {la1}
//FRAGMENT vwsm1=_sword_pbsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwsm1=_sword_vbum2
lda {m2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwsm1=vwsm2_rol_6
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
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwsm1=vwsm2_plus_vwsm3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
//FRAGMENT vwsm1=vwsm2_minus_vwsc1
lda {m2}
sec
sbc #<{c1}
sta {m1}
lda {m2}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuc1_band_vbuc2
lda #{c2}
and {c1}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwsm1=vwsm2_minus_vwsm3
lda {m2}
sec
sbc {m3}
sta {m1}
lda {m2}+1
sbc {m3}+1
sta {m1}+1
//FRAGMENT vbsm1=vbsm2
lda {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {m1}
//FRAGMENT vwum1=_word_vbum2
lda {m2}
sta {m1}
lda #0
sta {m1}+1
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
//FRAGMENT vwum1=vwum2_plus_vbum3
lda {m3}
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=_word_pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol_2
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT pbuz1=pbuz2_plus_vwuc1
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT pwuz1=pwuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vwsm1=_inc_vwsm1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT pwsc1_derefidx_vbum1=vwsm2
ldy {m1}
lda {m2}
sta {c1},y
lda {m2}+1
sta {c1}+1,y
//FRAGMENT pduc1_derefidx_vbum1=vduc2
ldy {m1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
lda #<{c2}>>$10
sta {c1}+2,y
lda #>{c2}>>$10
sta {c1}+3,y
//FRAGMENT pduc1_derefidx_vbum1=vbuc2
ldy {m1}
lda #{c2}
sta {c1},y
lda #0
sta {c1}+1,y
sta {c1}+2,y
sta {c1}+3,y
//FRAGMENT pbsz1=pbsz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT pbsz1=pbsz2_plus_vwum3
lda {z2}
clc
adc {m3}
sta {z1}
lda {z2}+1
adc {m3}+1
sta {z1}+1
//FRAGMENT pbsc1_derefidx_vbum1=_deref_pbsz2
ldy #0
lda ({z2}),y
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=_deref_pbuz2
ldy #0
lda ({z2}),y
ldy {m1}
sta {c1},y
//FRAGMENT qssz1=qssz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT qssc1_derefidx_vbum1=_deref_qssz2
ldx {m1}
ldy #$00
lda ({z2}),y
sta {c1},x
iny
lda ({z2}),y
sta {c1}+1,x
//FRAGMENT pbuz1=pbuz2_plus_1
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT pbuc1_derefidx_vbum1=pbuz2_derefidx_vbuc2
ldx {m1}
ldy #{c2}
lda ({z2}),y
sta {c1},x
//FRAGMENT pwsz1=pwsz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT pwsz1=pwsz2_plus_vwum3
lda {z2}
clc
adc {m3}
sta {z1}
lda {z2}+1
adc {m3}+1
sta {z1}+1
//FRAGMENT pwsc1_derefidx_vbum1=_deref_pwsz2
ldx {m1}
ldy #0
lda ({z2}),y
sta {c1},x
iny
lda ({z2}),y
sta {c1}+1,x
//FRAGMENT pbuc1_derefidx_vbum1=pbuc2_derefidx_vbum2
ldy {m2}
lda {c2},y
ldy {m1}
sta {c1},y
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_minus_1
ldy {m2}
ldx {c1},y
dex
stx {m1}
//FRAGMENT vdum1=vwum2_dword_vbuc1
lda {m2}
sta {m1}+2
lda {m2}+1
sta {m1}+3
lda #{c1}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuc1_plus_vbsc2
lda #{c2}
sta $ff
clc
adc {c1}
sta {m1}
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1
sta {m1}+1
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_bxor_vbuc2
lda #{c2}
ldy {m2}
eor {c1},y
sta {m1}
//FRAGMENT vwum1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {m1}
lda {m2}+1
and #>{c1}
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
//FRAGMENT vwum1=vwum1_plus_1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vwum1=vwum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT pwuz1=pwuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbom1=vbom2
lda {m2}
sta {m1}
//FRAGMENT vbom1=vbum2_lt_vbuc1
lda {m2}
cmp #{c1}
lda #0
rol
eor #1
sta {m1}
//FRAGMENT vbom1_then_la1
lda {m1}
cmp #0
bne {la1}
//FRAGMENT vwum1_neq_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bne {la1}
lda {m1}
cmp #<{c1}
bne {la1}
//FRAGMENT vdum1=_dword_pwuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
iny
lda {c1},y
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
//FRAGMENT pbuz1=pbuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=_deref_pbuz2_ror_5
ldy #0
lda ({z2}),y
lsr
lsr
lsr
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
//FRAGMENT vwuz1=vwum2_bor_vwuc1
lda {m2}
ora #<{c1}
sta {z1}
lda {m2}+1
ora #>{c1}
sta {z1}+1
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
//FRAGMENT vwum1=pbuc1_derefidx_(pbuc2_derefidx_vbum2)
ldx {m2}
ldy {c2},x
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuc1_ror_2
lda {c1}+1
lsr
sta {m1}+1
lda {c1}
ror
sta {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vbum1=vbum2_minus_vbuc1
lda {m2}
sec
sbc #{c1}
sta {m1}
//FRAGMENT vwsm1=vwsm2_rol_vbuc1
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
//FRAGMENT vwum1=vwum1_ror_vbum2
ldy {m2}
!:
lsr {m1}+1
ror {m1}
dey
bne !-
!e:
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_plus_vbum3
lda {m3}
ldy {m2}
clc
adc {c1},y
sta {m1}
//FRAGMENT vwum1=_word_pbsc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
// sign-extend the byte
ora #$7f
bmi !+
lda #0
!:
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_plus_vwum3
ldy {m2}
clc
lda {m3}
adc {c1},y
sta {m1}
lda {m3}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT pbsc1_derefidx_vbum1=pbsc1_derefidx_vbum1_plus_pbsc2_derefidx_vbum2
ldy {m2}
lda {c2},y
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbum1_gt_0_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq !+
bpl {la1}
!:
//FRAGMENT vdum1=vdum2_ror_3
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
lsr {m1}+3
ror {m1}+2
ror {m1}+1
ror {m1}
lsr {m1}+3
ror {m1}+2
ror {m1}+1
ror {m1}
//FRAGMENT vwum1=_word_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vbum1=vbum2_rol_5
lda {m2}
asl
asl
asl
asl
asl
sta {m1}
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
//FRAGMENT _deref_pbuc1=_deref_pbuc1_plus_1
inc {c1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_band_vbuc2
lda #{c2}
ldy {m2}
and {c1},y
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_band_vbum2
lda {m2}
ldy {m1}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_bor_vbuc2
lda #{c2}
ldy {m1}
ora {c1},y
sta {c1},y
//FRAGMENT pssc1_eq_pssz1_then_la1
lda {z1}
cmp #<{c1}
bne !+
lda {z1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT 0_neq_vwum1_then_la1
lda {m1}
ora {m1}+1
bne {la1}
//FRAGMENT vwum1_lt_vbuc1_then_la1
lda {m1}+1
bne !+
lda {m1}
cmp #{c1}
bcc {la1}
!:
//FRAGMENT vwum1=vwum2_rol_5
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
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT _deref_pwuz1=vwuz2
ldy #0
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
//FRAGMENT pbuz1=qbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vbum1=vbum2_ror_5
lda {m2}
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=vbum2_rol_7
lda {m2}
asl
asl
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT pbuc1_derefidx_vbum1=vwum2
ldy {m1}
lda {m2}
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbum1=vbsm2
lda {m2}
ldy {m1}
sta {c1},y
//FRAGMENT vwum1=_word_pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT qvoz1=qvoc1_plus_vwum2
lda #<{c1}
clc
adc {m2}
sta {z1}
lda #>{c1}
adc {m2}+1
sta {z1}+1
//FRAGMENT _deref_qssz1_eq_pssz2_then_la1
ldy #0
lda ({z1}),y
cmp {z2}
bne !+
iny
lda ({z1}),y
cmp {z2}+1
beq {la1}
!:
//FRAGMENT 0_eq__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
cmp #0
beq {la1}
//FRAGMENT vwum1=_deref_pbuc1
lda {c1}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol_4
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
asl {m1}
rol {m1}+1
//FRAGMENT pbuz1_derefidx_vbuc1=vwum2
ldy #{c1}
lda {m2}
sta ({z1}),y
//FRAGMENT _deref_qvoz1=pvoz2
ldy #0
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
//FRAGMENT _deref_pbuz1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
ldy #0
sta ({z1}),y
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
//FRAGMENT _deref_pbuz1=_inc__deref_pbuz2
ldy #0
lda ({z2}),y
inc
ldy #0
sta ({z1}),y
//FRAGMENT 0_neq_pwuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1}+1,y
ora {c1},y
bne {la1}
//FRAGMENT vwum1=vwuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_1
clc
lda {m2}
adc #1
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbum1
lda {c1}
ora {m1}
sta {c1}
//FRAGMENT vwum1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vdum1=vwum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
//FRAGMENT vbom1=vbum2_neq_vbuc1
lda {m2}
eor #{c1}
beq !+
lda #1
!:
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_ror_5
ldy {m2}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT _deref_pwuc1=_deref_pwuc1_plus_vwum1
clc
lda {c1}
adc {m1}
sta {c1}
lda {c1}+1
adc {m1}+1
sta {c1}+1
//FRAGMENT _deref_pwuc1=_deref_pwuc1_minus_vwum1
lda {c1}
sec
sbc {m1}
sta {c1}
lda {c1}+1
sbc {m1}+1
sta {c1}+1
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_minus_vwum2
ldy {m1}
lda {c1},y
sec
sbc {m2}
sta {c1},y
lda {c1}+1,y
sbc {m2}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_plus_vwum2
ldy {m1}
lda {c1},y
clc
adc {m2}
sta {c1},y
lda {c1}+1,y
adc {m2}+1
sta {c1}+1,y
//FRAGMENT vwum1=pbuc1_derefidx_vbum2_word_pbuc2_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}+1
lda {c2},y
sta {m1}
//FRAGMENT vwum1=vwuz2_band_vwuc1
lda {z2}
and #<{c1}
sta {m1}
lda {z2}+1
and #>{c1}
sta {m1}+1
//FRAGMENT pbuz1=pbum2
lda {m2}
sta {z1}
lda {m2}+1
sta {z1}+1
//FRAGMENT vbum1=_byte0_pbuz2
lda {z2}
sta {m1}
//FRAGMENT vbum1=_neg_vbum2
lda {m2}
eor #$ff
clc
adc #$01
sta {m1}
//FRAGMENT pbuz1=pbuz1_plus_vwuc1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwum1=vwum1_minus_vbum2
sec
lda {m1}
sbc {m2}
sta {m1}
bcs !+
dec {m1}+1
!:
//FRAGMENT vbum1=_byte1_pbuz2
lda {z2}+1
sta {m1}
//FRAGMENT vwum1=vwum1_minus_vwuc1
lda {m1}
sec
sbc #<{c1}
sta {m1}
lda {m1}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT 0_eq_vwum1_then_la1
lda {m1}
ora {m1}+1
beq {la1}
//FRAGMENT vwum1=vwum2_minus_vwuc1
sec
lda {m2}
sbc #<{c1}
sta {m1}
lda {m2}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=_neg_vbum1
lda {m1}
eor #$ff
clc
adc #$01
sta {m1}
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
//FRAGMENT pssz1=pssc1_plus_vbum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
//FRAGMENT pbuz1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbum2
lda {m2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT 0_eq_pbuz1_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
beq {la1}
//FRAGMENT pssz1=vbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwum1_ge_vbuc1_then_la1
lda {m1}+1
bne {la1}
lda {m1}
cmp #{c1}
bcs {la1}
!:
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_band_vbuc2
lda #{c2}
ldy #{c1}
and ({z2}),y
sta {m1}
//FRAGMENT pbuz1=pbuz1_plus_vwum2
clc
lda {z1}
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
//FRAGMENT pbuz1=pbuz1_minus_vwuc1
lda {z1}
sec
sbc #<{c1}
sta {z1}
lda {z1}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT pbuz1_derefidx_vbuc1_eq_0_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
beq {la1}
//FRAGMENT vbum1_lt__deref_pbuz2_then_la1
ldy #0
lda ({z2}),y
cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT vbum1_le__deref_pbuz2_then_la1
ldy #0
lda ({z2}),y
cmp {m1}
bcs {la1}
//FRAGMENT _deref_qssc1=qssz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
sta {c1}
iny
lda ({z1}),y
sta {c1}+1
//FRAGMENT pssz1=qssz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT _deref_qssc1=pssz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
//FRAGMENT pbuc1_derefidx_(pbuc2_derefidx_vbum1)=vbuc3
lda #{c3}
ldy {m1}
ldx {c2},y
sta {c1},x
//FRAGMENT _deref_pbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
ldy #0
sta ({z1}),y
//FRAGMENT vdum1=vdum2_minus_1
sec
lda {m2}
sbc #1
sta {m1}
lda {m2}+1
sbc #0
sta {m1}+1
lda {m2}+2
sbc #0
sta {m1}+2
lda {m2}+3
sbc #0
sta {m1}+3
//FRAGMENT vwum1=vbum2_word_pbuc1_derefidx_vbum3
lda {m2}
ldy {m3}
sta {m1}+1
lda {c1},y
sta {m1}
//FRAGMENT vwum1_eq_vwum2_then_la1
lda {m1}
cmp {m2}
bne !+
lda {m1}+1
cmp {m2}+1
beq {la1}
!:
//FRAGMENT pwuz1=pwuz2_plus_vwuc1
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT pssc1_neq_pssz1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT pwuz1_derefidx_vbuc1=_deref_pbuc2
lda {c2}
ldy #{c1}
sta ({z1}),y
lda #0
iny
sta ({z1}),y
//FRAGMENT vbum1_lt_pbuz2_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z2}),y

cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT 0_neq_vwsm1_then_la1
lda {m1}+1
ora {m1}
bne {la1}
//FRAGMENT pwuz1_derefidx_vbum2=vwum3
ldy {m2}
lda {m3}
sta ({z1}),y
iny
lda {m3}+1
sta ({z1}),y
//FRAGMENT qssz1_derefidx_vbum2=pssz3
ldy {m2}
lda {z3}
sta ({z1}),y
iny
lda {z3}+1
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vwum3
lda {m3}
ldy {m2}
sta ({z1}),y
//FRAGMENT 0_neq_pbuz1_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z1}),y

cmp #0
bne {la1}
//FRAGMENT _deref_pssc1=_memset_vbuc2
ldy #{c2}
lda #0
!:
dey
sta {c1},y
bne !-
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_plus__deref_pbuc2
lda {c2}
ldy #{c1}
clc
adc ({z2}),y
sta {m1}
//FRAGMENT _deref_pwuz1=vwum2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT _deref_pbuc1_lt_vbuc2_then_la1
lda {c1}
cmp #{c2}
bcc {la1}
//FRAGMENT vbum1=_byte2_vdum2
lda {m2}+2
sta {m1}
//FRAGMENT vwum1=_word0_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_minus_vwum3
lda {m2}
sec
sbc {m3}
sta {m1}
lda {m2}+1
sbc {m3}+1
sta {m1}+1
//FRAGMENT vdum1=vbuc1
lda #{c1}
sta {m1}
lda #0
sta {m1}+1
sta {m1}+2
sta {m1}+3
//FRAGMENT pbuz1_derefidx_vbum2=vbum3
lda {m3}
ldy {m2}
sta ({z1}),y
//FRAGMENT vwum1=vwum1_ror_7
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
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vbum1_lt__deref_pbuc1_then_la1
lda {m1}
cmp {c1}
bcc {la1}
//FRAGMENT pwuz1_derefidx_vbuc1_lt_vwum2_then_la1
ldy #{c1}
iny
lda ({z1}),y
cmp {m2}+1
bcc {la1}
bne !+
dey
lda ({z1}),y
cmp {m2}
bcc {la1}
!:
//FRAGMENT pbuz1_derefidx_vbuc1=_deref_pbuc2
lda {c2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuc1=_deref_pwuc2
ldy #{c1}
lda {c2}
sta ({z1}),y
iny
lda {c2}+1
sta ({z1}),y
//FRAGMENT vbum1=_deref_pbuc1_minus__deref_pbuc2
lda {c1}
sec
sbc {c2}
sta {m1}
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
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
ldy #{c1}
sta ({z1}),y
ldy #{c2}+1
lda ({z1}),y
ldy #{c1}+1
sta ({z1}),y
//FRAGMENT vdum1=_dword_pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
//FRAGMENT vbum1=vbum1_bor_vbum2
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_plus_1
inc {m1}
//FRAGMENT vbum1=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vwum1=vwum1_plus_pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vbum1=vbum2_plus_vbum1
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_ror_2
lda {m1}
lsr
lsr
sta {m1}
//FRAGMENT pssz1=_deref_qssz1
ldy #0
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vwum1=vwum1_bor_vwum2
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vbum1=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT vdum1=vdum1_ror_3
lsr {m1}+3
ror {m1}+2
ror {m1}+1
ror {m1}
lsr {m1}+3
ror {m1}+2
ror {m1}+1
ror {m1}
lsr {m1}+3
ror {m1}+2
ror {m1}+1
ror {m1}
//FRAGMENT vbum1=vbum1_rol_5
lda {m1}
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum1_band_vbuc2
lda #{c2}
ldy {m1}
and {c1},y
sta {m1}
//FRAGMENT pwuz1=pwuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vwum1=vwum1_ror_4
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwum1=vwum1_band_vbuc1
lda #{c1}
and {m1}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT pssz1=pssz1_plus_vwum2
clc
lda {z1}
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
//FRAGMENT qssz1=qssz1_plus_1
clc
lda {z1}
adc #1
sta {z1}
lda {z1}+1
adc #0
sta {z1}+1
//FRAGMENT vbum1=vbum2_bor_vbum1
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vdum1=vdum1_rol_8
lda {m1}+2
sta {m1}+3
lda {m1}+1
sta {m1}+2
lda {m1}
sta {m1}+1
lda #0
sta {m1}
//FRAGMENT vwsm1=vwsm1_ror_2
lda {m1}+1
cmp #$80
ror {m1}+1
ror {m1}
lda {m1}+1
cmp #$80
ror {m1}+1
ror {m1}
//FRAGMENT vbum1=vbum1_rol_2
lda {m1}
asl
asl
sta {m1}
//FRAGMENT pbuz1=pbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vwum1=vwum1_minus_pwuc1_derefidx_vbum2
ldy {m2}
lda {m1}
sec
sbc {c1},y
sta {m1}
lda {m1}+1
sbc {c1}+1,y
sta {m1}+1
//FRAGMENT vwsm1=vwsm2_plus_vwsm1
clc
lda {m1}
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_minus_vwsc1
lda {m1}
sec
sbc #<{c1}
sta {m1}
lda {m1}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_rol_6
lda {m1}+1
sta $ff
lda {m1}
sta {m1}+1
lda #0
sta {m1}
lsr $ff
ror {m1}+1
ror {m1}
lsr $ff
ror {m1}+1
ror {m1}
//FRAGMENT vwsm1=vwsm2_minus_vwsm1
lda {m2}
sec
sbc {m1}
sta {m1}
lda {m2}+1
sbc {m1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_rol_vbum2
ldy {m2}
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=vwum1_rol_2
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbum1
ldy {m1}
lda ({z2}),y
sta {m1}
//FRAGMENT pwsz1=pwsz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT pbsz1=pbsz1_plus_vwum2
clc
lda {z1}
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
//FRAGMENT qssz1=qssz1_plus_vwum2
lda {z1}
clc
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
//FRAGMENT pwsz1=pwsz1_plus_vwum2
clc
lda {z1}
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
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
//FRAGMENT vwum1=vwum1_ror_2
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vwsm1=vwsm1_rol_vbuc1
ldy #{c1}
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_plus_vwum1
ldy {m2}
clc
lda {m1}
adc {c1},y
sta {m1}
lda {m1}+1
adc {c1}+1,y
sta {m1}+1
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
//FRAGMENT vbum1=vbum1_ror_5
lda {m1}
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vwum1=vwum1_rol_5
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT pssz1=qssz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vbom1=vbum1_neq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum1_ror_5
ldy {m1}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vwum1=vwum1_ror_3
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vbum1=vbum1_rol_7
lda {m1}
asl
asl
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vdum1=vdum1_minus_1
sec
lda {m1}
sbc #1
sta {m1}
lda {m1}+1
sbc #0
sta {m1}+1
lda {m1}+2
sbc #0
sta {m1}+2
lda {m1}+3
sbc #0
sta {m1}+3
//FRAGMENT pwuz1=pwuz1_plus_vwuc1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_plus_vbum1
lda {m1}
ldy {m2}
clc
adc {c1},y
sta {m1}
//FRAGMENT vwum1=vwum1_plus_vbum2
lda {m2}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vwum1=vwuc1_plus_vwum1
lda {m1}
clc
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=vbum1_minus_vbuc1
lda {m1}
sec
sbc #{c1}
sta {m1}
//FRAGMENT vwuz1=vwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwum1=vwuz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT vbuz1=vbuz2
lda {z2}
sta {z1}
//FRAGMENT vwuz1_le_0_then_la1
lda {z1}
bne !+
lda {z1}+1
beq {la1}
!:
//FRAGMENT pbuz1=pbuz2_plus_vwuz3
lda {z2}
clc
adc {z3}
sta {z1}
lda {z2}+1
adc {z3}+1
sta {z1}+1
//FRAGMENT _deref_pbuz1=vbuz2
lda {z2}
ldy #0
sta ({z1}),y
//FRAGMENT vbuz1=vbum2_ror_2
lda {m2}
lsr
lsr
sta {z1}
//FRAGMENT vbuz1_lt_vbuc1_then_la1
lda {z1}
cmp #{c1}
bcc {la1}
//FRAGMENT 0_eq_pbuc1_derefidx_vbuz1_then_la1
ldy {z1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_le_0_then_la1
ldy {z1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuz1=_dec_pbuc1_derefidx_vbuz1
ldx {z1}
dec {c1},x
//FRAGMENT 0_neq_pbuc1_derefidx_vbuz1_then_la1
ldy {z1}
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuz1
ldy {z1}
lda {c2},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_minus_1
ldy {z1}
lda {c1},y
sec
sbc #1
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuc2
lda #{c2}
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1_ge_vbuc2_then_la1
ldy {z1}
lda {c1},y
cmp #{c2}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_plus_1
ldy {z1}
lda {c1},y
inc
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1_neq_vbuc2_then_la1
lda #{c2}
ldy {z1}
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_lt_vbuc2_then_la1
ldy {z1}
lda {c1},y
cmp #{c2}
bcc {la1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1
ldx {z1}
inc {c1},x
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_band_vbuc2
lda #{c2}
ldy {z1}
and {c1},y
sta {c1},y
//FRAGMENT vbum1=vbuz2_rol_2
lda {z2}
asl
asl
sta {m1}
//FRAGMENT vwsz1=vwsm2
lda {m2}
sta {z1}
lda {m2}+1
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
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
//FRAGMENT vwsz1_ge_0_then_la1
lda {z1}+1
bpl {la1}
//FRAGMENT vwsz1=vbsc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vwum1=vwuz2_ror_2
lda {z2}+1
lsr
sta {m1}+1
lda {z2}
ror
sta {m1}
lsr {m1}+1
ror {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {m1}
//FRAGMENT vwum1=vwuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {m1}
lda #0
adc {z2}+1
sta {m1}+1
//FRAGMENT vwsm1=vwsz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT vbum1=_byte0_vwuz2
lda {z2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwuz2
lda {z2}+1
sta {m1}
//FRAGMENT vwsm1=vwsz2_plus_vbsc1
lda {z2}
clc
adc #<{c1}
sta {m1}
lda {z2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwsz1_le_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT vbum1=pbuc1_derefidx_(pbuc2_derefidx_vbuz2)
ldx {z2}
ldy {c2},x
ldx {c1},y
stx {m1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_plus_pbsc2_derefidx_vbuz1
ldx {z1}
lda {c1},x
ldy {c2},x
sty $ff
clc
adc $ff
sta {c1},x
//FRAGMENT 0_eq_pbsc1_derefidx_vbuz1_then_la1
ldy {z1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbsc1_derefidx_vbuz1_le_0_then_la1
ldy {z1}
lda {c1},y
cmp #1
bmi {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_lt_pbuc2_derefidx_vbuz1_then_la1
ldy {z1}
lda {c1},y
cmp {c2},y
bcc {la1}
//FRAGMENT pbsc1_derefidx_vbuz1_ge_0_then_la1
ldy {z1}
lda {c1},y
cmp #0
bpl {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_gt_pbuc2_derefidx_vbuz1_then_la1
ldy {z1}
lda {c2},y
cmp {c1},y
bcc {la1}
//FRAGMENT pbsc1_derefidx_vbuz1=vbsc2
lda #{c2}
ldy {z1}
sta {c1},y
//FRAGMENT vwsm1=vwsz2_ror_2
lda {z2}+1
cmp #$80
ror
sta {m1}+1
lda {z2}
ror
sta {m1}
lda {m1}+1
cmp #$80
ror {m1}+1
ror {m1}
//FRAGMENT vbum1=vbuc1_bor_vbuz2
lda #{c1}
ora {z2}
sta {m1}
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuc2_then_la1
ldy {z1}
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_plus_pbuc2_derefidx_vbuz1
ldy {z1}
lda {c1},y
clc
adc {c2},y
sta {c1},y
//FRAGMENT vwuz1=_word1_pduc1_derefidx_vbum2
ldy {m2}
lda {c1}+2,y
sta {z1}
lda {c1}+3,y
sta {z1}+1
//FRAGMENT vwsz1_lt_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT vwsz1_lt_vwsc1_then_la1
lda {z1}
cmp #<{c1}
lda {z1}+1
sbc #>{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbum1=_byte0_vwsz2
lda {z2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwsz2
lda {z2}+1
sta {m1}
//FRAGMENT vwuz1_lt_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vbuz1=pbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1_eq_vbuc1_then_la1
lda #{c1}
cmp {z1}
beq {la1}
//FRAGMENT vbsz1=_deref_pbsz2
ldy #0
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=vbuz2
lda {z2}
ldy {z1}
sta {c1},y
//FRAGMENT vwuz1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbsz1=pbsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
//FRAGMENT vbum1=vwuz2
lda {z2}
sta {m1}
//FRAGMENT vbuz1=vbum2_band_vbuc1
lda #{c1}
and {m2}
sta {z1}
//FRAGMENT vbum1=vbuz2_band_vbuc1
lda #{c1}
and {z2}
sta {m1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz1
ldy {z1}
lda {c1},y
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1_neq_vbuz2_then_la1
lda {z2}
ldy {z1}
cmp {c1},y
bne {la1}
//FRAGMENT vbum1=vbuz2_rol_4
lda {z2}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vwuz1=vbuz2_word_vbuz3
lda {z2}
sta {z1}+1
lda {z3}
sta {z1}
//FRAGMENT vbuz1_ge__deref_pbuc1_then_la1
lda {z1}
cmp {c1}
bcs {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuz1
lda {z1}
ldy {c2}
sta {c1},y
//FRAGMENT vwuz1=vbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbum1=vbum2_plus_vbuz3
lda {m2}
clc
adc {z3}
sta {m1}
//FRAGMENT vwuz1=_inc_vwuz1
inc {z1}
bne !+
inc {z1}+1
!:
//FRAGMENT vbuz1_ge_vbuc1_then_la1
lda {z1}
cmp #{c1}
bcs {la1}
//FRAGMENT vbuz1=vbuz2_plus_1
lda {z2}
inc
sta {z1}
//FRAGMENT vbum1=vbuz2_ror_1
lda {z2}
lsr
sta {m1}
//FRAGMENT vbuz1=vbum2_bor_vbum3
lda {m2}
ora {m3}
sta {z1}
//FRAGMENT vbuz1=vbuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuz3
lda {z2}
ora {z3}
sta {z1}
//FRAGMENT vbum1=vbuz2_plus_1
lda {z2}
inc
sta {m1}
//FRAGMENT vbum1=vbuz2_ror_3
lda {z2}
lsr
lsr
lsr
sta {m1}
//FRAGMENT vwum1=_word_vbuz2
lda {z2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwuz1=vwuz2_plus_vwum3
lda {z2}
clc
adc {m3}
sta {z1}
lda {z2}+1
adc {m3}+1
sta {z1}+1
//FRAGMENT vbum1=vbuz2_rol_3
lda {z2}
asl
asl
asl
sta {m1}
//FRAGMENT vwuz1=vwuz2_plus_vbum3
lda {m3}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=vbum2_rol_1
lda {m2}
asl
sta {z1}
//FRAGMENT vbuz1=vbuz2_ror_2
lda {z2}
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=_word_pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_rol_2
lda {z2}
asl
sta {z1}
lda {z2}+1
rol
sta {z1}+1
asl {z1}
rol {z1}+1
//FRAGMENT vbum1=vbuz2_bor_vbuc1
lda #{c1}
ora {z2}
sta {m1}
//FRAGMENT vbuz1=vbuz2_plus_vbuz3
lda {z2}
clc
adc {z3}
sta {z1}
//FRAGMENT vbum1=_byte_vwuz2
lda {z2}
sta {m1}
//FRAGMENT vbuz1=vbuz2_rol_2
lda {z2}
asl
asl
sta {z1}
//FRAGMENT vbum1=vbuz2_plus_vbuz3
lda {z2}
clc
adc {z3}
sta {m1}
//FRAGMENT vwuz1=pwuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbuz1=pbuz2_derefidx_vbuz3
ldy {z3}
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1=vbuz2_rol_4
lda {z2}
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbum1=vbuz2_bor_vbum3
lda {m3}
ora {z2}
sta {m1}
//FRAGMENT vbuz1=vwuz2
lda {z2}
sta {z1}
//FRAGMENT vwuz1=vwum2
lda {m2}
sta {z1}
lda {m2}+1
sta {z1}+1
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuz2
ldy {z2}
lda {c2},y
ldy {z1}
sta {c1},y
//FRAGMENT vbum1=pbuc1_derefidx_vbuz2_minus_1
ldy {z2}
ldx {c1},y
dex
stx {m1}
//FRAGMENT pbuc1_derefidx_vbuz1=vbum2
lda {m2}
ldy {z1}
sta {c1},y
//FRAGMENT vwsz1=pwsc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vdum1=vwuz2_dword_vbuc1
lda {z2}
sta {m1}+2
lda {z2}+1
sta {m1}+3
lda #{c1}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwuz1=_deref_pwuc1_plus_vbsc2
lda #{c2}
sta $ff
clc
adc {c1}
sta {z1}
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1
sta {z1}+1
//FRAGMENT vbum1=pbuc1_derefidx_vbuz2_bxor_vbuc2
lda #{c2}
ldy {z2}
eor {c1},y
sta {m1}
//FRAGMENT vwuz1=_deref_pwuc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT pbuc1_derefidx_vbum1=vbuz2
lda {z2}
ldy {m1}
sta {c1},y
//FRAGMENT vwuz1=pwuc1_derefidx_vbum2_plus_vbuz3
lda {z3}
ldy {m2}
clc
adc {c1},y
sta {z1}
lda {c1}+1,y
adc #0
sta {z1}+1
//FRAGMENT vwum1=vwuz2_rol_1
lda {z2}
asl
sta {m1}
lda {z2}+1
rol
sta {m1}+1
//FRAGMENT pwuc1_derefidx_vbum1_neq_vwuz2_then_la1
ldy {m1}
lda {z2}+1
cmp {c1}+1,y
bne {la1}
lda {z2}
cmp {c1},y
bne {la1}
//FRAGMENT vbuz1_neq_vbuc1_then_la1
lda #{c1}
cmp {z1}
bne {la1}
//FRAGMENT vboz1=vbom2
lda {m2}
sta {z1}
//FRAGMENT vboz1=vbum2_lt_vbuc1
lda {m2}
cmp #{c1}
lda #0
rol
eor #1
sta {z1}
//FRAGMENT vboz1_then_la1
lda {z1}
cmp #0
bne {la1}
//FRAGMENT vwuz1_neq_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT vwuz1=vbum2
lda {m2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT pbuz1=pbuc1_plus_vwuz2
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuz2_ror_5
ldy #0
lda ({z2}),y
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=vwum2_rol_3
lda {m2}
asl
sta {z1}
lda {m2}+1
rol
sta {z1}+1
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
//FRAGMENT vwum1=vwuz2_ror_5
lda {z2}+1
lsr
sta {m1}+1
lda {z2}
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
//FRAGMENT vbuz1_neq_vbum2_then_la1
lda {m2}
cmp {z1}
bne {la1}
//FRAGMENT vbuz1_eq_vbuz2_then_la1
lda {z1}
cmp {z2}
beq {la1}
//FRAGMENT vwum1=pbuc1_derefidx_(pbuc2_derefidx_vbuz2)
ldx {z2}
ldy {c2},x
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbum1=vbuz2_minus_vbuc1
lda {z2}
sec
sbc #{c1}
sta {m1}
//FRAGMENT vbum1=vbuz2_minus_1
ldx {z2}
dex
stx {m1}
//FRAGMENT vwuz1=vwuz1_ror_vbum2
ldy {m2}
!:
lsr {z1}+1
ror {z1}
dey
bne !-
!e:
//FRAGMENT pwuc1_derefidx_vbum1=vwuz2
ldy {m1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT vbum1=pbuc1_derefidx_vbuz2_plus_vbuz3
lda {z3}
ldy {z2}
clc
adc {c1},y
sta {m1}
//FRAGMENT vwum1=_word_pbsc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {m1}
// sign-extend the byte
ora #$7f
bmi !+
lda #0
!:
sta {m1}+1
//FRAGMENT pbsc1_derefidx_vbuz1=pbsc1_derefidx_vbuz1_plus_pbsc2_derefidx_vbuz2
ldy {z2}
lda {c2},y
ldy {z1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuz1_gt_0_then_la1
ldy {z1}
lda {c1},y
cmp #0
beq !+
bpl {la1}
!:
//FRAGMENT vbum1=vbuz2_ror_7
lda {z2}
rol
rol
and #$01
sta {m1}
//FRAGMENT vwuz1=vwuz1_plus__deref_pwuc1
clc
lda {z1}
adc {c1}
sta {z1}
lda {z1}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vbum1=vbuz2_rol_7
lda {z2}
asl
asl
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuz1=vbum2_bor_vbuz3
lda {m2}
ora {z3}
sta {z1}
//FRAGMENT vwuz1=_word_pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=_deref_pbuc1
lda {c1}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_rol_4
lda {z2}
asl
sta {z1}
lda {z2}+1
rol
sta {z1}+1
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
//FRAGMENT pbuz1_derefidx_vbuc1=vwuz2
ldy #{c1}
lda {z2}
sta ({z1}),y
//FRAGMENT vwum1=vwuz2_plus_1
clc
lda {z2}
adc #1
sta {m1}
lda {z2}+1
adc #0
sta {m1}+1
//FRAGMENT vwum1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuz1_then_la1
ldy {z1}
lda {c1},y
cmp {z1}
beq {la1}
//FRAGMENT vbuz1=_byte0_pbuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_neg_vbum2
lda {m2}
eor #$ff
clc
adc #$01
sta {z1}
//FRAGMENT vwuz1_gt_vwum2_then_la1
lda {m2}+1
cmp {z1}+1
bcc {la1}
bne !+
lda {m2}
cmp {z1}
bcc {la1}
!:
//FRAGMENT 0_eq_vbuz1_then_la1
lda {z1}
beq {la1}
//FRAGMENT vwuz1=vwuz1_minus_vbuz2
sec
lda {z1}
sbc {z2}
sta {z1}
bcs !+
dec {z1}+1
!:
//FRAGMENT vwuz1=vwuz1_minus_vwuc1
lda {z1}
sec
sbc #<{c1}
sta {z1}
lda {z1}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT 0_eq_vwuz1_then_la1
lda {z1}
ora {z1}+1
beq {la1}
//FRAGMENT vwuz1=_word_vbuz2
lda {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vbuz1_neq_0_then_la1
lda {z1}
bne {la1}
//FRAGMENT vwuz1=vwuz1_plus_vwuz2
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=vbuz1_ror_1
lsr {z1}
//FRAGMENT vwuz1=vwuz1_rol_1
asl {z1}
rol {z1}+1
//FRAGMENT vbuz1=vwum2
lda {m2}
sta {z1}
//FRAGMENT vbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1=_byte_vwum2
lda {m2}
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2_ror_5
ldy {z2}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuz3
ldy {z3}
lda ({z2}),y
sta {m1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbum2_ror_5
ldy {m2}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbuz1_lt_pbuz2_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z2}),y

cmp {z1}
beq !+
bcs {la1}
!:
//FRAGMENT pwuz1_derefidx_vbum2=vwuz3
ldy {m2}
lda {z3}
sta ({z1}),y
iny
lda {z3}+1
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuz2=vwum3
lda {m3}
ldy {z2}
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuc1=vwuz2
ldy #{c1}
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuz2=vbuz3
lda {z3}
ldy {z2}
sta ({z1}),y
//FRAGMENT vwuz1=vwum2_minus_vwuc1
sec
lda {m2}
sbc #<{c1}
sta {z1}
lda {m2}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_ror_7
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
//FRAGMENT vbuz1=vbuz1_band_vbuc1
lda #{c1}
and {z1}
sta {z1}
//FRAGMENT vbuz1=vbuz1_bor_vbuz2
lda {z1}
ora {z2}
sta {z1}
//FRAGMENT pbuz1=pbuz2_plus_vwuz1
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=vbuz1_ror_2
lda {z1}
lsr
lsr
sta {z1}
//FRAGMENT vbum1=vbum1_plus_vbuz2
lda {m1}
clc
adc {z2}
sta {m1}
//FRAGMENT vbuz1=vbuz2_bor_vbuz1
lda {z1}
ora {z2}
sta {z1}
//FRAGMENT vwuz1=vwuz1_plus_vwum2
clc
lda {z1}
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_rol_2
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
//FRAGMENT vbuz1=vbuz1_rol_2
lda {z1}
asl
asl
sta {z1}
//FRAGMENT vbuz1=pbuz2_derefidx_vbuz1
ldy {z1}
lda ({z2}),y
sta {z1}
//FRAGMENT vwuz1=pwuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vbum1=vbuz2_bor_vbum1
lda {m1}
ora {z2}
sta {m1}
//FRAGMENT vwuz1=_deref_pwuz1
ldy #0
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT pbuz1=pbuc1_plus_vwuz1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=vbum2_bor_vbuz1
lda {m2}
ora {z1}
sta {z1}
//FRAGMENT vwuz1=vwuz1_plus_vbum2
lda {m2}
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
//FRAGMENT pbuc1_derefidx_vbum1_neq_vbuz2_then_la1
lda {z2}
ldy {m1}
cmp {c1},y
bne {la1}
//FRAGMENT vwuz1=vbum2_word_vbum3
lda {m2}
sta {z1}+1
lda {m3}
sta {z1}
//FRAGMENT pssm1=_deref_qssc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT pssm1=qssm2_derefidx_vbuc1
ldy #{c1}
lda {m2}
sta $fe
lda {m2}+1
sta $ff
lda ($fe),y
sta {m1}
iny
lda ($fe),y
sta {m1}+1
//FRAGMENT vwsm1=_sword_pbsm2_derefidx_vbuc1
NO_SYNTHESIS
//FRAGMENT vwsm1=_sword_pbsm2_derefidx_vbsc1
NO_SYNTHESIS
//FRAGMENT vwsm1=_sword_pbsm2_derefidx_vwuc1
NO_SYNTHESIS
//FRAGMENT vwsm1=_sword_pbsm2_derefidx_vwsc1
NO_SYNTHESIS
//FRAGMENT vwsm1=_sword_pbsm2_derefidx_vduc1
NO_SYNTHESIS
//FRAGMENT vwsm1=_sword_pbsm2_derefidx_vdsc1
NO_SYNTHESIS
//FRAGMENT vbsm1=pbsm2_derefidx_vbuc1
ldy #{c1}
lda {m2}
sta $fe
lda {m2}+1
sta $ff
lda ($fe),y
sta {m1}
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_plus_vbuz3
lda {z3}
ldy {m2}
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT pwum1=pwuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=_deref_pwum1
NO_SYNTHESIS
//FRAGMENT pbum1=pbuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vbum1=_deref_pbum2_ror_5
ldy {m2}
sty $fe
ldy {m2}+1
sty $ff
ldy #0
lda ($fe),y
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vwum1=vwum2_bor_vwuc1
lda {m2}
ora #<{c1}
sta {m1}
lda {m2}+1
ora #>{c1}
sta {m1}+1
//FRAGMENT vbuz1=_deref_pbum2_ror_5
ldy {m2}
sty $fe
ldy {m2}+1
sty $ff
ldy #0
lda ($fe),y
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT _deref_pwum1=vwum2
NO_SYNTHESIS
//FRAGMENT pssm1=pssm1_plus_vwum2
clc
lda {m1}
adc {m2}
sta {m1}
lda {m1}+1
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=_word__deref_pbum2
ldy {m2}
sty $fe
ldy {m2}+1
sty $ff
ldy #0
lda ($fe),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT pssz1=qssm2_derefidx_vbuc1
ldy #{c1}
lda {m2}
sta $fe
lda {m2}+1
sta $ff
lda ($fe),y
sta {z1}
iny
lda ($fe),y
sta {z1}+1
//FRAGMENT vbum1=pbum2_derefidx_vbuc1
ldy #{c1}
lda {m2}
sta $fe
lda {m2}+1
sta $ff
lda ($fe),y
sta {m1}
//FRAGMENT pssm1=pssm2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
//FRAGMENT pssm1=qssm1_derefidx_vbuc1
ldy #{c1}
lda {m1}
sta $fe
lda {m1}+1
sta $ff
lda ($fe),y
sta {m1}
iny
lda ($fe),y
sta {m1}+1
//FRAGMENT pssz1=pssm2
lda {m2}
sta {z1}
lda {m2}+1
sta {z1}+1
//FRAGMENT pbum1=pbuc1_plus_vwuz2
lda {z2}
clc
adc #<{c1}
sta {m1}
lda {z2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT _deref_pbuz1=_inc__deref_pbum2
ldy {m2}
sty $fe
ldy {m2}+1
sty $ff
ldy #0
lda ($fe),y
inc
ldy #0
sta ({z1}),y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc2_derefidx_vbuz2
ldy {z2}
lda {c2},y
ldy {m1}
sta {c1},y
//FRAGMENT pssm1=qssz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT pbuz1=pbum2_plus_vwuc1
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT pssz1=_deref_qssm2
lda {m2}
sta $fe
lda {m2}+1
sta $ff
ldy #0
lda ($fe),y
sta {z1}
iny
lda ($fe),y
sta {z1}+1
//FRAGMENT pssz1=qssm2_derefidx_vbum3
ldy {m3}
lda {m2}
sta $fe
lda {m2}+1
sta $ff
lda ($fe),y
sta {z1}
iny
lda ($fe),y
sta {z1}+1
//FRAGMENT pssm1=pssz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT pbum1_derefidx_vbuc1=_deref_pbuc2
lda {c2}
ldy {m1}
sty $fe
ldy {m1}+1
sty $ff
ldy #{c1}
sta ($fe),y
//FRAGMENT pwum1_derefidx_vbuc1=_deref_pwuc2
NO_SYNTHESIS
//FRAGMENT pwum1_derefidx_vbsc1=_deref_pwuc2
NO_SYNTHESIS
//FRAGMENT pwum1_derefidx_vwuc1=_deref_pwuc2
NO_SYNTHESIS
//FRAGMENT pwum1_derefidx_vwsc1=_deref_pwuc2
NO_SYNTHESIS
//FRAGMENT pwum1_derefidx_vduc1=_deref_pwuc2
NO_SYNTHESIS
//FRAGMENT pwum1_derefidx_vdsc1=_deref_pwuc2
NO_SYNTHESIS
//FRAGMENT pbum1_derefidx_vbuc1=vbum2
lda {m2}
ldy {m1}
sty $fe
ldy {m1}+1
sty $ff
ldy #{c1}
sta ($fe),y
//FRAGMENT pbuz1=pbum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {z1}
lda #0
adc {m2}+1
sta {z1}+1
//FRAGMENT pbum1_derefidx_vbuc1=vbuc2
lda #{c2}
ldy {m1}
sty $fe
ldy {m1}+1
sty $ff
ldy #{c1}
sta ($fe),y
//FRAGMENT vwuz1=_word_vbum2
lda {m2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vbom1=vboz2
lda {z2}
sta {m1}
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
//FRAGMENT vbuaa=_byte1_vwum1
lda {m1}+1
//FRAGMENT vbuxx=_byte1_vwum1
ldx {m1}+1
//FRAGMENT _deref_pbuc1=vbuaa
sta {c1}
//FRAGMENT vbuaa=_byte0_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte0_vwum1
ldx {m1}
//FRAGMENT vbuaa=_deref_pbuc1
lda {c1}
//FRAGMENT vbuxx=_deref_pbuc1
ldx {c1}
//FRAGMENT vbuz1=vbuaa
sta {z1}
//FRAGMENT vbuaa=vbuz1
lda {z1}
//FRAGMENT vbuxx=vbuz1
ldx {z1}
//FRAGMENT 0_eq_vbuaa_then_la1
cmp #0
beq {la1}
//FRAGMENT vbum1=vbuaa
sta {m1}
//FRAGMENT vbuaa_neq_vbuc1_then_la1
cmp #{c1}
bne {la1}
//FRAGMENT vbuaa_eq_vbuc1_then_la1
cmp #{c1}
beq {la1}
//FRAGMENT _deref_pbuz1=vbuxx
txa
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=vbuyy
tya
ldy #0
sta ({z1}),y
//FRAGMENT vbuaa=vbum1_band_vbuc1
lda #{c1}
and {m1}
//FRAGMENT vbuxx=vbum1_band_vbuc1
lda #{c1}
and {m1}
tax
//FRAGMENT vbuyy=vbum1_band_vbuc1
lda #{c1}
and {m1}
tay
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
//FRAGMENT vbuaa=vbum1
lda {m1}
//FRAGMENT vbuxx=vbum1
ldx {m1}
//FRAGMENT vbuaa_lt_vbuc1_then_la1
cmp #{c1}
bcc {la1}
//FRAGMENT 0_eq_pbuc1_derefidx_vbuaa_then_la1
tay
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT 0_eq_pbuc1_derefidx_vbuxx_then_la1
lda {c1},x
cmp #0
beq {la1}
//FRAGMENT 0_eq_pbuc1_derefidx_vbuyy_then_la1
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT vbum1=vbuxx_rol_1
txa
asl
sta {m1}
//FRAGMENT vbum1=vbuyy_rol_1
tya
asl
sta {m1}
//FRAGMENT vbuaa=vbum1_rol_1
lda {m1}
asl
//FRAGMENT vbuaa=vbuxx_rol_1
txa
asl
//FRAGMENT vbuaa=vbuyy_rol_1
tya
asl
//FRAGMENT vbuxx=vbum1_rol_1
lda {m1}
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
//FRAGMENT vbuyy=vbum1_rol_1
lda {m1}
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
//FRAGMENT pbuc1_derefidx_vbuxx=vbuc2
lda #{c2}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuc2
lda #{c2}
sta {c1},y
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
//FRAGMENT _deref_pwuc1=vbuaa
sta {c1}
lda #0
sta {c1}+1
//FRAGMENT _deref_pwuc1=vbuxx
txa
sta {c1}
lda #0
sta {c1}+1
//FRAGMENT _deref_pwuc1=vbuyy
tya
sta {c1}
lda #0
sta {c1}+1
//FRAGMENT vbuaa=_deref_pwuc1
lda {c1}
//FRAGMENT vbuxx=_deref_pwuc1
ldx {c1}
//FRAGMENT pbuc1_derefidx_vbuxx=_dec_pbuc1_derefidx_vbuxx
dec {c1},x
//FRAGMENT 0_neq_pbuc1_derefidx_vbuxx_then_la1
lda {c1},x
cmp #0
bne {la1}
//FRAGMENT 0_neq_pbuc1_derefidx_vbuyy_then_la1
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_plus_pbsc2_derefidx_vbum1
ldx {m1}
tay
lda {c2},x
sta $ff
clc
adc {c1},y
sta {c1},y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,y
sta {c1}+1,y
//FRAGMENT pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta $ff
clc
adc {c1},x
sta {c1},x
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,x
sta {c1}+1,x
//FRAGMENT pwsc1_derefidx_vbuyy=pwsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbum1
ldx {m1}
lda {c2},x
sta $ff
clc
adc {c1},y
sta {c1},y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,y
sta {c1}+1,y
//FRAGMENT pwsc1_derefidx_vbum1=pwsc1_derefidx_vbum1_plus_pbsc2_derefidx_vbuxx
ldy {m1}
lda {c2},x
sta $ff
clc
adc {c1},y
sta {c1},y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,y
sta {c1}+1,y
//FRAGMENT pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_plus_pbsc2_derefidx_vbuxx
tay
lda {c2},x
sta $ff
clc
adc {c1},y
sta {c1},y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,y
sta {c1}+1,y
//FRAGMENT pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuxx
txa
tay
lda {c2},y
sta $ff
clc
adc {c1},x
sta {c1},x
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,x
sta {c1}+1,x
//FRAGMENT pwsc1_derefidx_vbuyy=pwsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbuxx
lda {c2},x
sta $ff
clc
adc {c1},y
sta {c1},y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,y
sta {c1}+1,y
//FRAGMENT pwsc1_derefidx_vbum1=pwsc1_derefidx_vbum1_plus_pbsc2_derefidx_vbuyy
ldx {m1}
lda {c2},y
sta $ff
clc
adc {c1},x
sta {c1},x
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,x
sta {c1}+1,x
//FRAGMENT pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_plus_pbsc2_derefidx_vbuyy
tax
lda {c2},y
sta $ff
clc
adc {c1},x
sta {c1},x
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,x
sta {c1}+1,x
//FRAGMENT pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuyy
lda {c2},y
sta $ff
clc
adc {c1},x
sta {c1},x
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,x
sta {c1}+1,x
//FRAGMENT pwsc1_derefidx_vbuyy=pwsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbuyy
tya
tax
lda {c2},x
sta $ff
clc
adc {c1},y
sta {c1},y
iny
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {c1}+1,y
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx
lda {c2},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_minus_vbuc2
lda {c1},x
sec
sbc #{c2}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx_le_0_then_la1
lda {c1},x
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_le_0_then_la1
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuyy
lda {c2},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_minus_1
lda {c1},x
sec
sbc #1
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_minus_1
lda {c1},y
sec
sbc #1
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx_ge_vbuc2_then_la1
lda {c1},x
cmp #{c2}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_ge_vbuc2_then_la1
lda {c1},y
cmp #{c2}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_1
lda {c1},x
inc
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_1
lda {c1},y
inc
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx_neq_vbuc2_then_la1
lda {c1},x
cmp #{c2}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_neq_vbuc2_then_la1
lda #{c2}
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_lt_vbuc2_then_la1
lda {c1},x
cmp #{c2}
bcc {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_lt_vbuc2_then_la1
lda {c1},y
cmp #{c2}
bcc {la1}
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
//FRAGMENT 0_neq_pbuc1_derefidx_vbuaa_then_la1
tay
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx
inc {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
sta {c1},y
//FRAGMENT vbum1=vbuxx
stx {m1}
//FRAGMENT vbuaa=vbum1_rol_2
lda {m1}
asl
asl
//FRAGMENT vbuxx=vbum1_rol_2
lda {m1}
asl
asl
tax
//FRAGMENT vbuyy=vbum1_rol_2
lda {m1}
asl
asl
tay
//FRAGMENT vbum1=vbuxx_rol_2
txa
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_rol_2
txa
asl
asl
//FRAGMENT vbuxx=vbuxx_rol_2
txa
asl
asl
tax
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
//FRAGMENT pduc1_derefidx_vbuaa=vdum1
tay
lda {m1}
sta {c1},y
lda {m1}+1
sta {c1}+1,y
lda {m1}+2
sta {c1}+2,y
lda {m1}+3
sta {c1}+3,y
//FRAGMENT pduc1_derefidx_vbuxx=vdum1
lda {m1}
sta {c1},x
lda {m1}+1
sta {c1}+1,x
lda {m1}+2
sta {c1}+2,x
lda {m1}+3
sta {c1}+3,x
//FRAGMENT pduc1_derefidx_vbuyy=vdum1
lda {m1}
sta {c1},y
lda {m1}+1
sta {c1}+1,y
lda {m1}+2
sta {c1}+2,y
lda {m1}+3
sta {c1}+3,y
//FRAGMENT vwum1=_word1_pduc1_derefidx_vbuxx
txa
tay
lda {c1}+2,y
sta {m1}
lda {c1}+3,y
sta {m1}+1
//FRAGMENT vwum1=_word1_pduc1_derefidx_vbuyy
lda {c1}+2,y
sta {m1}
lda {c1}+3,y
sta {m1}+1
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx
lda {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy
lda {c1},y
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
//FRAGMENT vbum1=vbuxx_bor_vbum2
txa
ora {m2}
sta {m1}
//FRAGMENT vbuaa=vbuxx_bor_vbum1
txa
ora {m1}
//FRAGMENT vbuxx=vbuxx_bor_vbum1
txa
ora {m1}
tax
//FRAGMENT vbuyy=vbuxx_bor_vbum1
txa
ora {m1}
tay
//FRAGMENT vbum1=vbuyy_bor_vbum2
tya
ora {m2}
sta {m1}
//FRAGMENT vbuaa=vbuyy_bor_vbum1
tya
ora {m1}
//FRAGMENT vbuxx=vbuyy_bor_vbum1
tya
ora {m1}
tax
//FRAGMENT vbuyy=vbuyy_bor_vbum1
tya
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
//FRAGMENT vbum1=vbuaa_bor_vbuxx
stx $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_vbuxx
stx $ff
ora $ff
//FRAGMENT vbuxx=vbuaa_bor_vbuxx
stx $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuaa_bor_vbuxx
stx $ff
ora $ff
tay
//FRAGMENT vbum1=vbuxx_bor_vbuxx
stx {m1}
//FRAGMENT vbuaa=_byte0_vwsm1
lda {m1}
//FRAGMENT vbuxx=_byte0_vwsm1
ldx {m1}
//FRAGMENT vbuaa=_byte1_vwsm1
lda {m1}+1
//FRAGMENT vbuxx=_byte1_vwsm1
ldx {m1}+1
//FRAGMENT pduc1_derefidx_vbuaa=pduc1_derefidx_vbuaa_plus_pduc2_derefidx_vbuaa
tay
clc
lda {c1},y
adc {c2},y
sta {c1},y
lda {c1}+1,y
adc {c2}+1,y
sta {c1}+1,y
lda {c1}+2,y
adc {c2}+2,y
sta {c1}+2,y
lda {c1}+3,y
adc {c2}+3,y
sta {c1}+3,y
//FRAGMENT pduc1_derefidx_vbuxx=pduc1_derefidx_vbuxx_plus_pduc2_derefidx_vbuxx
lda {c1},x
clc
adc {c2},x
sta {c1},x
lda {c1}+1,x
adc {c2}+1,x
sta {c1}+1,x
lda {c1}+2,x
adc {c2}+2,x
sta {c1}+2,x
lda {c1}+3,x
adc {c2}+3,x
sta {c1}+3,x
//FRAGMENT pduc1_derefidx_vbuyy=pduc1_derefidx_vbuyy_plus_pduc2_derefidx_vbuyy
lda {c1},y
clc
adc {c2},y
sta {c1},y
lda {c1}+1,y
adc {c2}+1,y
sta {c1}+1,y
lda {c1}+2,y
adc {c2}+2,y
sta {c1}+2,y
lda {c1}+3,y
adc {c2}+3,y
sta {c1}+3,y
//FRAGMENT vbuaa=pbuc1_derefidx_(pbuc2_derefidx_vbum1)
ldx {m1}
ldy {c2},x
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_(pbuc2_derefidx_vbum1)
ldx {m1}
ldy {c2},x
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_(pbuc2_derefidx_vbum1)
ldy {m1}
ldx {c2},y
ldy {c1},x
//FRAGMENT vbum1=pbuc1_derefidx_(pbuc2_derefidx_vbuxx)
ldy {c2},x
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_(pbuc2_derefidx_vbuxx)
ldy {c2},x
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_(pbuc2_derefidx_vbuxx)
ldy {c2},x
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_(pbuc2_derefidx_vbuxx)
ldy {c2},x
lda {c1},y
tay
//FRAGMENT vbum1=pbuc1_derefidx_(pbuc2_derefidx_vbuyy)
ldx {c2},y
lda {c1},x
sta {m1}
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
//FRAGMENT vbum1=vbuaa_bor_vbuyy
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_vbuyy
sty $ff
ora $ff
//FRAGMENT vbuxx=vbuaa_bor_vbuyy
sty $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuaa_bor_vbuyy
sty $ff
ora $ff
tay
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuxx
lda {c1},x
ldy {c2},x
sty $ff
clc
adc $ff
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbuyy
lda {c1},y
ldx {c2},y
stx $ff
clc
adc $ff
sta {c1},y
//FRAGMENT 0_eq_pbsc1_derefidx_vbuxx_then_la1
lda {c1},x
cmp #0
beq {la1}
//FRAGMENT 0_eq_pbsc1_derefidx_vbuyy_then_la1
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbsc1_derefidx_vbuxx_le_0_then_la1
lda {c1},x
cmp #1
bmi {la1}
//FRAGMENT pbsc1_derefidx_vbuyy_le_0_then_la1
lda {c1},y
cmp #1
bmi {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_lt_pbuc2_derefidx_vbuxx_then_la1
txa
tay
lda {c1},x
cmp {c2},y
bcc {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_lt_pbuc2_derefidx_vbuyy_then_la1
lda {c1},y
cmp {c2},y
bcc {la1}
//FRAGMENT pbsc1_derefidx_vbuxx_ge_0_then_la1
lda {c1},x
cmp #0
bpl {la1}
//FRAGMENT pbsc1_derefidx_vbuyy_ge_0_then_la1
lda {c1},y
cmp #0
bpl {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_gt_pbuc2_derefidx_vbuxx_then_la1
txa
tay
lda {c2},x
cmp {c1},y
bcc {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_gt_pbuc2_derefidx_vbuyy_then_la1
lda {c2},y
cmp {c1},y
bcc {la1}
//FRAGMENT pbsc1_derefidx_vbuxx=vbsc2
lda #{c2}
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuyy=vbsc2
lda #{c2}
sta {c1},y
//FRAGMENT vbuaa=vbuc1_bor_vbum1
lda #{c1}
ora {m1}
//FRAGMENT vbuxx=vbuc1_bor_vbum1
lda #{c1}
ora {m1}
tax
//FRAGMENT vbuyy=vbuc1_bor_vbum1
lda #{c1}
ora {m1}
tay
//FRAGMENT vbum1=vbuc1_bor_vbuxx
txa
ora #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_bor_vbuxx
txa
ora #{c1}
//FRAGMENT vbuxx=vbuc1_bor_vbuxx
txa
ora #{c1}
tax
//FRAGMENT vbuyy=vbuc1_bor_vbuxx
txa
ora #{c1}
tay
//FRAGMENT pbuc1_derefidx_vbuxx_eq_vbuc2_then_la1
lda {c1},x
cmp #{c2}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_vbuc2_then_la1
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT 0_eq_pwuc1_derefidx_vbuaa_then_la1
tay
lda {c1},y
ora {c1}+1,y
beq {la1}
//FRAGMENT 0_eq_pwuc1_derefidx_vbuxx_then_la1
txa
tay
lda {c1},y
ora {c1}+1,y
beq {la1}
//FRAGMENT 0_eq_pwuc1_derefidx_vbuyy_then_la1
lda {c1},y
ora {c1}+1,y
beq {la1}
//FRAGMENT pwuc1_derefidx_vbuxx=_dec_pwuc1_derefidx_vbuxx
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
//FRAGMENT pwuc1_derefidx_vbuyy=_dec_pwuc1_derefidx_vbuyy
tya
tax
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
//FRAGMENT vbum1=vbuaa_band_vbuc1
and #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuaa_band_vbuc1
and #{c1}
//FRAGMENT vbuxx=vbuaa_band_vbuc1
and #{c1}
tax
//FRAGMENT vbuyy=vbuaa_band_vbuc1
and #{c1}
tay
//FRAGMENT vbum1=vbuxx_band_vbuc1
txa
and #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuxx_band_vbuc1
txa
and #{c1}
//FRAGMENT vbuxx=vbuxx_band_vbuc1
txa
and #{c1}
tax
//FRAGMENT vbuyy=vbuxx_band_vbuc1
txa
and #{c1}
tay
//FRAGMENT vbum1=vbuyy_band_vbuc1
tya
and #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuyy_band_vbuc1
tya
and #{c1}
//FRAGMENT vbuxx=vbuyy_band_vbuc1
tya
and #{c1}
tax
//FRAGMENT vbuyy=vbuyy_band_vbuc1
tya
and #{c1}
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
//FRAGMENT vwsm1=pwsc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vwsm1=pwsc1_derefidx_vbuxx
lda {c1},x
sta {m1}
lda {c1}+1,x
sta {m1}+1
//FRAGMENT vwsm1=pwsc1_derefidx_vbuyy
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT 0_eq_vbuxx_then_la1
cpx #0
beq {la1}
//FRAGMENT vwsm1=vwsm1_rol_vbuxx
beq !e+
!:
asl {m1}
rol {m1}+1
dex
bne !-
!e:
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_pbuc2_derefidx_vbuxx
lda {c1},x
clc
adc {c2},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_pbuc2_derefidx_vbuyy
lda {c1},y
clc
adc {c2},y
sta {c1},y
//FRAGMENT vbum1=vbuc1_bor_vbuyy
tya
ora #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuc1_bor_vbuyy
tya
ora #{c1}
//FRAGMENT vbuxx=vbuc1_bor_vbuyy
tya
ora #{c1}
tax
//FRAGMENT vbuyy=vbuc1_bor_vbuyy
tya
ora #{c1}
tay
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
//FRAGMENT pvoz1=qvoz2_derefidx_vbuaa
tay
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT pvoz1=qvoz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT pvoz1=qvoz2_derefidx_vbuyy
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbuaa=pbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
tay
//FRAGMENT vbum1=pbuz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {m1}
//FRAGMENT vbuaa=pbuz1_derefidx_vbuxx
txa
tay
lda ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbuxx
txa
tay
lda ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuxx
txa
tay
lda ({z1}),y
tay
//FRAGMENT vbuxx_eq_vbuc1_then_la1
cpx #{c1}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_plus_vbuc2
tay
lda #{c2}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_vbuc2
lda #{c2}
clc
adc {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_vbuc2
lda #{c2}
clc
adc {c1},y
sta {c1},y
//FRAGMENT vbsaa=_deref_pbsz1
ldy #0
lda ({z1}),y
//FRAGMENT vbsxx=_deref_pbsz1
ldy #0
lda ({z1}),y
tax
//FRAGMENT vbsyy=_deref_pbsz1
ldy #0
lda ({z1}),y
tay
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
//FRAGMENT pbuc1_derefidx_vbuxx=vbum1
lda {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbum1=vbuxx
ldy {m1}
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbuxx
txa
sta {c1},x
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
//FRAGMENT vbuaa=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
//FRAGMENT vbuxx=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
tax
//FRAGMENT vbuyy=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
tay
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
//FRAGMENT vbum1=vbuxx_bor_vbuc1
txa
ora #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuxx_bor_vbuc1
txa
ora #{c1}
//FRAGMENT vbuxx=vbuxx_bor_vbuc1
txa
ora #{c1}
tax
//FRAGMENT vbuyy=vbuxx_bor_vbuc1
txa
ora #{c1}
tay
//FRAGMENT vbum1=vbuyy_bor_vbuc1
tya
ora #{c1}
sta {m1}
//FRAGMENT vbuaa=vbuyy_bor_vbuc1
tya
ora #{c1}
//FRAGMENT vbuxx=vbuyy_bor_vbuc1
tya
ora #{c1}
tax
//FRAGMENT vbuyy=vbuyy_bor_vbuc1
tya
ora #{c1}
tay
//FRAGMENT vbuaa=vwuz1
lda {z1}
//FRAGMENT vbuxx=vwuz1
ldx {z1}
//FRAGMENT vbuaa_ge_vbuc1_then_la1
cmp #{c1}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_eq_0_then_la1
lda {c1},x
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_0_then_la1
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_le_pbuc2_derefidx_vbuxx_then_la1
txa
tay
lda {c2},x
cmp {c1},y
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_le_pbuc2_derefidx_vbuyy_then_la1
lda {c2},y
cmp {c1},y
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_ge_pbuc2_derefidx_vbuxx_then_la1
txa
tay
lda {c1},x
cmp {c2},y
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_ge_pbuc2_derefidx_vbuyy_then_la1
lda {c1},y
cmp {c2},y
bcs {la1}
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
//FRAGMENT vbuz1=pbuc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuxx
lda {c1},x
sta {z1}
//FRAGMENT vbuaa=vbuz1_band_vbuc1
lda #{c1}
and {z1}
//FRAGMENT vbuxx=vbuz1_band_vbuc1
lda #{c1}
and {z1}
tax
//FRAGMENT vbuyy=vbuz1_band_vbuc1
lda #{c1}
and {z1}
tay
//FRAGMENT vbuxx_eq_0_then_la1
cpx #0
beq {la1}
//FRAGMENT vbuxx_neq_vbuc1_then_la1
cpx #{c1}
bne {la1}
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
//FRAGMENT vwum1=vwum2_plus_pbuc1_derefidx_vbuaa
tay
lda {c1},y
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_pbuc1_derefidx_vbuxx
lda {c1},x
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus_pbuc1_derefidx_vbuyy
lda {c1},y
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vbuz1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {z1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuz1
ldy {z1}
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuz1
ldy {z1}
ldx {c1},y
//FRAGMENT vbuxx_eq_vbum1_then_la1
cpx {m1}
beq {la1}
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx
lda {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy
lda {c1},y
tay
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_plus_vbum1
tay
lda {c1},y
clc
adc {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_vbum1
lda {c1},x
clc
adc {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_vbum1
lda {c1},y
clc
adc {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_vbuaa
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_plus_vbuaa
tax
tay
txa
clc
adc {c1},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_vbuaa
clc
adc {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_vbuaa
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_vbuxx
ldy {m1}
txa
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_plus_vbuxx
tay
txa
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_vbuxx
txa
clc
adc {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_vbuxx
txa
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_vbuyy
tya
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_plus_vbuyy
tax
tya
clc
adc {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_vbuyy
tya
clc
adc {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_plus_vbuyy
tya
clc
adc {c1},y
sta {c1},y
//FRAGMENT vbuxx_neq_0_then_la1
cpx #0
bne {la1}
//FRAGMENT vwum1=_word1_pduc1_derefidx_vbuaa
tay
lda {c1}+2,y
sta {m1}
lda {c1}+3,y
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbuz1_neq_vbuxx_then_la1
ldy {z1}
txa
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_neq_vbuyy_then_la1
tya
ldy {z1}
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_neq_vbuz1_then_la1
lda {c1},x
cmp {z1}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_neq_vbuxx_then_la1
txa
tay
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_neq_vbuyy_then_la1
lda {c1},x
tax
stx $ff
cpy $ff
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_neq_vbuz1_then_la1
lda {c1},y
cmp {z1}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_neq_vbuxx_then_la1
txa
cmp {c1},y
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_neq_vbuyy_then_la1
tya
cmp {c1},y
bne {la1}
//FRAGMENT vbuyy=pbuc1_derefidx_vbuz1
ldx {z1}
ldy {c1},x
//FRAGMENT vbuaa=vbuz1_rol_4
lda {z1}
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuz1_rol_4
lda {z1}
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuz1_rol_4
lda {z1}
asl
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
//FRAGMENT vbuaa_ge__deref_pbuc1_then_la1
cmp {c1}
bcs {la1}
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
//FRAGMENT vbuaa=vbuz1_rol_1
lda {z1}
asl
//FRAGMENT vbuxx=vbuz1_rol_1
lda {z1}
asl
tax
//FRAGMENT vbuyy=vbuz1_rol_1
lda {z1}
asl
tay
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_plus_vbuxx
ldy {m2}
txa
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_plus_vbuyy
tya
ldy {m2}
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuaa_plus_vbum2
tay
lda {m2}
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuaa_plus_vbuxx
tay
txa
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuaa_plus_vbuyy
tax
tya
clc
adc {c1},x
sta {m1}
lda {c1}+1,x
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx_plus_vbum2
lda {m2}
clc
adc {c1},x
sta {m1}
lda {c1}+1,x
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx_plus_vbuxx
txa
clc
adc {c1},x
sta {m1}
lda {c1}+1,x
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx_plus_vbuyy
tya
clc
adc {c1},x
sta {m1}
lda {c1}+1,x
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy_plus_vbum2
lda {m2}
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy_plus_vbuxx
txa
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy_plus_vbuyy
tya
clc
adc {c1},y
sta {m1}
lda {c1}+1,y
adc #0
sta {m1}+1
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
//FRAGMENT qssc1_derefidx_vbuaa=pssz1
tay
lda {z1}
sta {c1},y
lda {z1}+1
sta {c1}+1,y
//FRAGMENT qssc1_derefidx_vbuxx=pssz1
lda {z1}
sta {c1},x
lda {z1}+1
sta {c1}+1,x
//FRAGMENT qssc1_derefidx_vbuyy=pssz1
lda {z1}
sta {c1},y
lda {z1}+1
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuc2
tay
lda #{c2}
sta {c1},y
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
//FRAGMENT pbuc1_derefidx_vbuyy=vbum1
lda {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=vbuxx
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbuyy
tya
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbuyy
tya
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuyy
tya
sta {c1},y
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
//FRAGMENT vwum1=vwum2_minus_pwuc1_derefidx_vbuxx
lda {m2}
sec
sbc {c1},x
sta {m1}
lda {m2}+1
sbc {c1}+1,x
sta {m1}+1
//FRAGMENT vwum1=vwum2_minus_pwuc1_derefidx_vbuyy
lda {m2}
sec
sbc {c1},y
sta {m1}
lda {m2}+1
sbc {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx_minus_pwuc2_derefidx_vbuxx
lda {c1},x
sec
sbc {c2},x
sta {m1}
lda {c1}+1,x
sbc {c2}+1,x
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy_minus_pwuc2_derefidx_vbuyy
lda {c1},y
sec
sbc {c2},y
sta {m1}
lda {c1}+1,y
sbc {c2}+1,y
sta {m1}+1
//FRAGMENT pwuc1_derefidx_vbuxx=_inc_pwuc1_derefidx_vbuxx
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT vbuz1=vbuxx
stx {z1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbuxx
txa
ora {c1}
sta {c1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbuyy
tya
ora {c1}
sta {c1}
//FRAGMENT vbuaa=vbum1_rol_7
lda {m1}
asl
asl
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbum1_rol_7
lda {m1}
asl
asl
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbum1_rol_7
lda {m1}
asl
asl
asl
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuxx_rol_7
txa
asl
asl
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_rol_7
txa
asl
asl
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuxx_rol_7
txa
asl
asl
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuxx_rol_7
txa
asl
asl
asl
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuyy_rol_7
tya
asl
asl
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_rol_7
tya
asl
asl
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuyy_rol_7
tya
asl
asl
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuyy_rol_7
tya
asl
asl
asl
asl
asl
asl
asl
tay
//FRAGMENT vbuaa=vbum1_ror_1
lda {m1}
lsr
//FRAGMENT vbuxx=vbum1_ror_1
lda {m1}
lsr
tax
//FRAGMENT vbuyy=vbum1_ror_1
lda {m1}
lsr
tay
//FRAGMENT vbum1=vbuaa_ror_1
lsr
sta {m1}
//FRAGMENT vbuaa=vbuaa_ror_1
lsr
//FRAGMENT vbuxx=vbuaa_ror_1
lsr
tax
//FRAGMENT vbuyy=vbuaa_ror_1
lsr
tay
//FRAGMENT vbum1=vbuxx_ror_1
txa
lsr
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_1
txa
lsr
//FRAGMENT vbuxx=vbuxx_ror_1
txa
lsr
tax
//FRAGMENT vbuyy=vbuxx_ror_1
txa
lsr
tay
//FRAGMENT vbum1=vbuyy_ror_1
tya
lsr
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_1
tya
lsr
//FRAGMENT vbuxx=vbuyy_ror_1
tya
lsr
tax
//FRAGMENT vbuyy=vbuyy_ror_1
tya
lsr
tay
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbuaa
ora {c1}
sta {c1}
//FRAGMENT vbuaa=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
//FRAGMENT vbuxx=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
tax
//FRAGMENT vbuyy=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
tay
//FRAGMENT vbum1=vbum2_plus_vbuxx
txa
clc
adc {m2}
sta {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuxx
txa
clc
adc {m1}
//FRAGMENT vbuxx=vbum1_plus_vbuxx
txa
clc
adc {m1}
tax
//FRAGMENT vbuyy=vbum1_plus_vbuxx
txa
clc
adc {m1}
tay
//FRAGMENT vbum1=vbum2_plus_vbuyy
tya
clc
adc {m2}
sta {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuyy
tya
clc
adc {m1}
//FRAGMENT vbuxx=vbum1_plus_vbuyy
tya
clc
adc {m1}
tax
//FRAGMENT vbuyy=vbum1_plus_vbuyy
tya
clc
adc {m1}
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
//FRAGMENT vbum1=vbuxx_plus_vbum2
txa
clc
adc {m2}
sta {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbum1
txa
clc
adc {m1}
//FRAGMENT vbuxx=vbuxx_plus_vbum1
txa
clc
adc {m1}
tax
//FRAGMENT vbuyy=vbuxx_plus_vbum1
txa
clc
adc {m1}
tay
//FRAGMENT vbum1=vbuxx_plus_vbuxx
txa
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbuxx
txa
asl
//FRAGMENT vbuxx=vbuxx_plus_vbuxx
txa
asl
tax
//FRAGMENT vbuyy=vbuxx_plus_vbuxx
txa
asl
tay
//FRAGMENT vbum1=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbuxx_plus_vbuyy
txa
sty $ff
clc
adc $ff
tax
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
//FRAGMENT 0_neq_vbuxx_then_la1
cpx #0
bne {la1}
//FRAGMENT vbuxx_ge_vbuc1_then_la1
cpx #{c1}
bcs {la1}
//FRAGMENT vbuaa=vbum1_plus_1
lda {m1}
inc
//FRAGMENT vbuxx=vbum1_plus_1
ldx {m1}
inx
//FRAGMENT vbum1=vbuxx_plus_1
inx
stx {m1}
//FRAGMENT vbuaa=vbum1_ror_3
lda {m1}
lsr
lsr
lsr
//FRAGMENT vbuxx=vbum1_ror_3
lda {m1}
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbum1_ror_3
lda {m1}
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuaa_ror_3
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuaa_ror_3
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuaa_ror_3
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuaa_ror_3
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuxx_ror_3
txa
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_3
txa
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuxx_ror_3
txa
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuxx_ror_3
txa
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuyy_ror_3
tya
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_3
tya
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuyy_ror_3
tya
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuyy_ror_3
tya
lsr
lsr
lsr
tay
//FRAGMENT pbuc1_derefidx_vbuaa=vbum1
tay
lda {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbuaa
ldy {m1}
sta {c1},y
//FRAGMENT vwsm1=_sword_vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbsaa=vbsm1
lda {m1}
//FRAGMENT vbsxx=vbsm1
ldx {m1}
//FRAGMENT vbum1=vbuaa_ror_4
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuaa=vbum1_ror_4
lda {m1}
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=vbuaa_ror_4
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=vbuyy_ror_4
tya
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
//FRAGMENT vbuxx=vbuaa_ror_4
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=vbuyy_ror_4
tya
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
//FRAGMENT vbuyy=vbuaa_ror_4
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbum1=vbuaa_plus_vbuc1
clc
adc #{c1}
sta {m1}
//FRAGMENT vbum1=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
sta {m1}
//FRAGMENT vbum1=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
//FRAGMENT vbuaa=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
//FRAGMENT vbuaa=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
//FRAGMENT vbuxx=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbuaa_plus_vbuc1
clc
adc #{c1}
tax
//FRAGMENT vbuxx=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
tax
//FRAGMENT vbuyy=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbuaa_plus_vbuc1
clc
adc #{c1}
tay
//FRAGMENT vbuyy=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
tay
//FRAGMENT vwum1=_word_vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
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
//FRAGMENT vbuaa=vbum1_rol_3
lda {m1}
asl
asl
asl
//FRAGMENT vbuxx=vbum1_rol_3
lda {m1}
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
//FRAGMENT vbum1=vbuxx_rol_3
txa
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_rol_3
txa
asl
asl
asl
//FRAGMENT vbuxx=vbuxx_rol_3
txa
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuxx_rol_3
txa
asl
asl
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
//FRAGMENT vwum1=_word_pbuc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_pbuc1_derefidx_vbuxx
lda {c1},x
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_pbuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbuaa=_byte_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte_vwum1
ldx {m1}
//FRAGMENT vbum1=vbum2_plus_vbuaa
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbuaa_plus_vbuaa
asl
sta {m1}
//FRAGMENT vbum1=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbum1=vbuyy_plus_vbuaa
sty $ff
clc
adc $ff
sta {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuaa
clc
adc {m1}
//FRAGMENT vbuaa=vbuaa_plus_vbuaa
asl
//FRAGMENT vbuaa=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
//FRAGMENT vbuaa=vbuyy_plus_vbuaa
sty $ff
clc
adc $ff
//FRAGMENT vbuxx=vbum1_plus_vbuaa
clc
adc {m1}
tax
//FRAGMENT vbuxx=vbuaa_plus_vbuaa
asl
tax
//FRAGMENT vbuxx=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
tax
//FRAGMENT vbuxx=vbuyy_plus_vbuaa
sty $ff
clc
adc $ff
tax
//FRAGMENT vbuyy=vbum1_plus_vbuaa
clc
adc {m1}
tay
//FRAGMENT vbuyy=vbuaa_plus_vbuaa
asl
tay
//FRAGMENT vbuyy=vbuxx_plus_vbuaa
stx $ff
clc
adc $ff
tay
//FRAGMENT vbuyy=vbuyy_plus_vbuaa
sty $ff
clc
adc $ff
tay
//FRAGMENT vbum1=pbuz2_derefidx_vbuyy
lda ({z2}),y
sta {m1}
//FRAGMENT vbuaa=pbuz1_derefidx_vbuyy
lda ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbuyy
lda ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuyy
lda ({z1}),y
tay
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
//FRAGMENT vbum1=vbuaa_bor_vbuaa
sta {m1}
//FRAGMENT pwsc1_derefidx_vbuxx=vwsm1
lda {m1}
sta {c1},x
lda {m1}+1
sta {c1}+1,x
//FRAGMENT pwsc1_derefidx_vbuyy=vwsm1
lda {m1}
sta {c1},y
lda {m1}+1
sta {c1}+1,y
//FRAGMENT vbuaa=vwum1
lda {m1}
//FRAGMENT vbuxx=vwum1
ldx {m1}
//FRAGMENT pduc1_derefidx_vbuaa=vduc2
tay
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
lda #<{c2}>>$10
sta {c1}+2,y
lda #>{c2}>>$10
sta {c1}+3,y
//FRAGMENT pduc1_derefidx_vbuxx=vduc2
txa
tay
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
lda #<{c2}>>$10
sta {c1}+2,y
lda #>{c2}>>$10
sta {c1}+3,y
//FRAGMENT pduc1_derefidx_vbuyy=vduc2
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
lda #<{c2}>>$10
sta {c1}+2,y
lda #>{c2}>>$10
sta {c1}+3,y
//FRAGMENT pduc1_derefidx_vbuxx=vbuc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuxx=vbsc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuxx=vwuc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuxx=vwsc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuyy=vbuc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuyy=vbsc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuyy=vwuc2
NO_SYNTHESIS
//FRAGMENT pduc1_derefidx_vbuyy=vwsc2
NO_SYNTHESIS
//FRAGMENT pbsc1_derefidx_vbuxx=_deref_pbsz1
ldy #0
lda ({z1}),y
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=_deref_pbuz1
ldy #0
lda ({z1}),y
sta {c1},x
//FRAGMENT qssc1_derefidx_vbuxx=_deref_qssz1
ldy #$00
lda ({z1}),y
sta {c1},x
iny
lda ({z1}),y
sta {c1}+1,x
//FRAGMENT qssc1_derefidx_vbuyy=_deref_qssz1
tya
tax
ldy #$00
lda ({z1}),y
sta {c1},x
iny
lda ({z1}),y
sta {c1}+1,x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
sta {c1},x
//FRAGMENT pwsc1_derefidx_vbuxx=_deref_pwsz1
ldy #0
lda ({z1}),y
sta {c1},x
iny
lda ({z1}),y
sta {c1}+1,x
//FRAGMENT pssz1=qssc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT pwuc1_derefidx_vbuaa=vbuc2
tay
lda #{c2}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbum1
ldx {m1}
lda {c2},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc2_derefidx_vbuxx
lda {c2},x
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx
lda {c2},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc2_derefidx_vbuyy
lda {c2},y
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy
lda {c2},y
sta {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_minus_1
ldy {m1}
lda {c1},y
sec
sbc #1
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_minus_1
ldy {m1}
ldx {c1},y
dex
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_minus_1
ldy {m1}
lda {c1},y
tay
dey
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_minus_1
lda {c1},x
sec
sbc #1
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_bxor_vbuc2
lda #{c2}
ldy {m1}
eor {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_bxor_vbuc2
lda #{c2}
ldx {m1}
eor {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_bxor_vbuc2
lda #{c2}
ldy {m1}
eor {c1},y
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_bxor_vbuc2
lda #{c2}
eor {c1},x
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_bxor_vbuc2
lda #{c2}
eor {c1},x
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_bxor_vbuc2
lda #{c2}
eor {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_bxor_vbuc2
lda #{c2}
eor {c1},x
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy_bxor_vbuc2
lda #{c2}
eor {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_bxor_vbuc2
lda #{c2}
eor {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_bxor_vbuc2
lda #{c2}
eor {c1},y
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_bxor_vbuc2
lda #{c2}
eor {c1},y
tay
//FRAGMENT vwum1=_word_vbuyy
tya
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbuz1=vbuxx
ldy {z1}
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuyy
tya
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbuz1
lda {z1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuz1
lda {z1}
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbuaa_neq_vwuc2_then_la1
tay
lda {c1}+1,y
cmp #>{c2}
bne {la1}
lda {c1},y
cmp #<{c2}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuxx_neq_vwuc2_then_la1
lda {c1}+1,x
cmp #>{c2}
bne {la1}
lda {c1},x
cmp #<{c2}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuyy_neq_vwuc2_then_la1
lda {c1}+1,y
cmp #>{c2}
bne {la1}
lda {c1},y
cmp #<{c2}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuxx_neq_vwum1_then_la1
lda {m1}+1
cmp {c1}+1,x
bne {la1}
lda {m1}
cmp {c1},x
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuyy_neq_vwum1_then_la1
lda {m1}+1
cmp {c1}+1,y
bne {la1}
lda {m1}
cmp {c1},y
bne {la1}
//FRAGMENT vbom1=vboaa
sta {m1}
//FRAGMENT vboaa=vbum1_lt_vbuc1
lda {m1}
cmp #{c1}
lda #0
rol
eor #1
//FRAGMENT vboxx=vbum1_lt_vbuc1
lda {m1}
cmp #{c1}
lda #0
rol
eor #1
tax
//FRAGMENT vboyy=vbum1_lt_vbuc1
lda {m1}
cmp #{c1}
lda #0
rol
eor #1
tay
//FRAGMENT vboaa_then_la1
cmp #0
bne {la1}
//FRAGMENT vboxx_then_la1
cpx #0
bne {la1}
//FRAGMENT vwuz1=pwuc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuxx
lda {c1},x
sta {z1}
lda {c1}+1,x
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuyy
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vdum1=_dword_pwuc1_derefidx_vbuxx
lda {c1},x
sta {m1}
inx
lda {c1},x
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
//FRAGMENT vwum1=vbuaa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=vbuyy
tya
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbuaa=_deref_pbuz1_ror_5
ldy #0
lda ({z1}),y
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=_deref_pbuz1_ror_5
ldy #0
lda ({z1}),y
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=_deref_pbuz1_ror_5
ldy #0
lda ({z1}),y
lsr
lsr
lsr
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
//FRAGMENT pbuc1_derefidx_vbuaa=vbuz1
tay
lda {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuaa
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuaa
tax
sta {c1},x
//FRAGMENT vbuxx_neq_vbum1_then_la1
cpx {m1}
bne {la1}
//FRAGMENT vbuz1=vbuaa_band_vbuc1
and #{c1}
sta {z1}
//FRAGMENT vbuz1=vbuxx_band_vbuc1
txa
and #{c1}
sta {z1}
//FRAGMENT vbuz1=vbuyy_band_vbuc1
tya
and #{c1}
sta {z1}
//FRAGMENT vbuz1_eq_vbuxx_then_la1
cpx {z1}
beq {la1}
//FRAGMENT vwum1=pbuc1_derefidx_(pbuc2_derefidx_vbuxx)
ldy {c2},x
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=pbuc1_derefidx_(pbuc2_derefidx_vbuyy)
ldx {c2},y
lda {c1},x
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbum1=vbuaa_minus_vbuc1
sec
sbc #{c1}
sta {m1}
//FRAGMENT vbum1=vbuxx_minus_vbuc1
txa
sec
sbc #{c1}
sta {m1}
//FRAGMENT vbum1=vbuyy_minus_vbuc1
tya
sec
sbc #{c1}
sta {m1}
//FRAGMENT vbuaa=vbum1_minus_vbuc1
lda {m1}
sec
sbc #{c1}
//FRAGMENT vbuaa=vbuaa_minus_vbuc1
sec
sbc #{c1}
//FRAGMENT vbuaa=vbuxx_minus_vbuc1
txa
sec
sbc #{c1}
//FRAGMENT vbuaa=vbuyy_minus_vbuc1
tya
sec
sbc #{c1}
//FRAGMENT vbuxx=vbum1_minus_vbuc1
lda {m1}
sec
sbc #{c1}
tax
//FRAGMENT vbuxx=vbuaa_minus_vbuc1
sec
sbc #{c1}
tax
//FRAGMENT vbuxx=vbuxx_minus_vbuc1
txa
sec
sbc #{c1}
tax
//FRAGMENT vbuxx=vbuyy_minus_vbuc1
tya
sec
sbc #{c1}
tax
//FRAGMENT vbuyy=vbum1_minus_vbuc1
lda {m1}
sec
sbc #{c1}
tay
//FRAGMENT vbuyy=vbuaa_minus_vbuc1
sec
sbc #{c1}
tay
//FRAGMENT vbuyy=vbuxx_minus_vbuc1
txa
sec
sbc #{c1}
tay
//FRAGMENT vbuyy=vbuyy_minus_vbuc1
tya
sec
sbc #{c1}
tay
//FRAGMENT vbuxx_lt_vbuc1_then_la1
cpx #{c1}
bcc {la1}
//FRAGMENT vbum1=vbuxx_minus_1
dex
stx {m1}
//FRAGMENT vbum1=vbuyy_minus_1
tya
sec
sbc #1
sta {m1}
//FRAGMENT vwum1=vwum1_ror_vbuaa
tay
!:
lsr {m1}+1
ror {m1}
dey
bne !-
!e:
//FRAGMENT vwum1=vwum1_ror_vbuxx
!:
lsr {m1}+1
ror {m1}
dex
bne !-
!e:
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_plus_vbuxx
ldy {m2}
txa
clc
adc {c1},y
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_plus_vbuyy
tya
ldy {m2}
clc
adc {c1},y
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_plus_vbum2
lda {c1},x
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_plus_vbuxx
txa
clc
adc {c1},x
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_plus_vbuyy
tya
clc
adc {c1},x
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy_plus_vbum2
lda {c1},y
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy_plus_vbuxx
txa
clc
adc {c1},y
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy_plus_vbuyy
tya
clc
adc {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_plus_vbum2
lda {m2}
ldy {m1}
clc
adc {c1},y
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_plus_vbuxx
ldy {m1}
txa
clc
adc {c1},y
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_plus_vbuyy
tya
ldy {m1}
clc
adc {c1},y
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_plus_vbum1
lda {c1},x
clc
adc {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_plus_vbuxx
txa
clc
adc {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_plus_vbuyy
tya
clc
adc {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_plus_vbum1
lda {c1},y
clc
adc {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_plus_vbuxx
txa
clc
adc {c1},y
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_plus_vbuyy
tya
clc
adc {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_plus_vbum2
lda {m2}
ldx {m1}
clc
adc {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_plus_vbuxx
txa
ldx {m1}
clc
adc {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_plus_vbuyy
ldx {m1}
tya
clc
adc {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_plus_vbum1
lda {c1},x
clc
adc {m1}
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_plus_vbuxx
txa
clc
adc {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_plus_vbuyy
tya
clc
adc {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_plus_vbum1
lda {c1},y
clc
adc {m1}
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_plus_vbuxx
txa
clc
adc {c1},y
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_plus_vbuyy
tya
clc
adc {c1},y
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_plus_vbum2
lda {m2}
ldy {m1}
clc
adc {c1},y
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_plus_vbuxx
ldy {m1}
txa
clc
adc {c1},y
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_plus_vbuyy
tya
ldy {m1}
clc
adc {c1},y
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_plus_vbum1
lda {c1},x
clc
adc {m1}
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_plus_vbuxx
txa
clc
adc {c1},x
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_plus_vbuyy
tya
clc
adc {c1},x
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_plus_vbum1
lda {c1},y
clc
adc {m1}
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_plus_vbuxx
txa
clc
adc {c1},y
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_plus_vbuyy
tya
clc
adc {c1},y
tay
//FRAGMENT vwum1=_word_pbsc1_derefidx_vbuxx
lda {c1},x
sta {m1}
// sign-extend the byte
ora #$7f
bmi !+
lda #0
!:
sta {m1}+1
//FRAGMENT vwum1=_word_pbsc1_derefidx_vbuyy
lda {c1},y
sta {m1}
// sign-extend the byte
ora #$7f
bmi !+
lda #0
!:
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx_plus_vwum2
clc
lda {m2}
adc {c1},x
sta {m1}
lda {m2}+1
adc {c1}+1,x
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy_plus_vwum2
clc
lda {m2}
adc {c1},y
sta {m1}
lda {m2}+1
adc {c1}+1,y
sta {m1}+1
//FRAGMENT pbsc1_derefidx_vbum1=pbsc1_derefidx_vbum1_plus_pbsc2_derefidx_vbuxx
lda {c2},x
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbum1=pbsc1_derefidx_vbum1_plus_pbsc2_derefidx_vbuyy
lda {c2},y
ldy {m1}
clc
adc {c1},y
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuxx=pbsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbum1
lda {c1},x
ldy {m1}
clc
adc {c2},y
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuxx=pbsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuxx
lda {c1},x
clc
adc {c2},x
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuxx=pbsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuyy
clc
lda {c2},y
adc {c1},x
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuyy=pbsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbum1
lda {c1},y
ldx {m1}
clc
adc {c2},x
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuyy=pbsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbuxx
clc
lda {c1},y
adc {c2},x
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuyy=pbsc1_derefidx_vbuyy_plus_pbsc2_derefidx_vbuyy
lda {c1},y
clc
adc {c2},y
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuxx_gt_0_then_la1
lda {c1},x
cmp #0
beq !+
bpl {la1}
!:
//FRAGMENT pbsc1_derefidx_vbuyy_gt_0_then_la1
lda {c1},y
cmp #0
beq !+
bpl {la1}
!:
//FRAGMENT vbuaa=vbuz1_ror_7
lda {z1}
rol
rol
and #$01
//FRAGMENT vbuxx=vbuz1_ror_7
lda {z1}
rol
rol
and #$01
tax
//FRAGMENT vbuyy=vbuz1_ror_7
lda {z1}
rol
rol
and #$01
tay
//FRAGMENT vbum1=vbuxx_ror_7
txa
rol
rol
and #$01
sta {m1}
//FRAGMENT vbuaa=vbuxx_ror_7
txa
rol
rol
and #$01
//FRAGMENT vbuxx=vbuxx_ror_7
txa
rol
rol
and #$01
tax
//FRAGMENT vbuyy=vbuxx_ror_7
txa
rol
rol
and #$01
tay
//FRAGMENT vbum1=vbuyy_ror_7
tya
rol
rol
and #$01
sta {m1}
//FRAGMENT vbuaa=vbuyy_ror_7
tya
rol
rol
and #$01
//FRAGMENT vbuxx=vbuyy_ror_7
tya
rol
rol
and #$01
tax
//FRAGMENT vbuyy=vbuyy_ror_7
tya
rol
rol
and #$01
tay
//FRAGMENT vwum1=vbuaa_word_vbuc1
ldy #{c1}
sta {m1}+1
sty {m1}
//FRAGMENT vwum1=vbuxx_word_vbuc1
lda #{c1}
stx {m1}+1
sta {m1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbuaa
tay
lda {c2},y
sta {c1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbuxx
lda {c2},x
sta {c1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbuyy
lda {c2},y
sta {c1}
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
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbuaa
tay
lda {c2},y
sta {c1}
lda {c2}+1,y
sta {c1}+1
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbuxx
lda {c2},x
sta {c1}
lda {c2}+1,x
sta {c1}+1
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbuyy
lda {c2},y
sta {c1}
lda {c2}+1,y
sta {c1}+1
//FRAGMENT vboaa=vbum1_eq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
eor #1
//FRAGMENT vboxx=vbum1_eq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
eor #1
tax
//FRAGMENT vboyy=vbum1_eq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
eor #1
tay
//FRAGMENT vbom1=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
sta {m1}
//FRAGMENT vboaa=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
//FRAGMENT vboxx=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
tax
//FRAGMENT vboyy=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
tay
//FRAGMENT vbom1=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
sta {m1}
//FRAGMENT vboaa=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
//FRAGMENT vboxx=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
tax
//FRAGMENT vboyy=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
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
//FRAGMENT vbuaa=vbum1_minus_1
lda {m1}
sec
sbc #1
//FRAGMENT vbuaa_lt__deref_pbuc1_then_la1
cmp {c1}
bcc {la1}
//FRAGMENT pwuc1_derefidx_vbuaa=vwuz1
tay
lda {z1}
sta {c1},y
lda {z1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=vwuz1
lda {z1}
sta {c1},x
lda {z1}+1
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=vwuz1
lda {z1}
sta {c1},y
lda {z1}+1
sta {c1}+1,y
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
//FRAGMENT vbuaa=_byte0_vwuz1
lda {z1}
//FRAGMENT vbuxx=_byte0_vwuz1
ldx {z1}
//FRAGMENT vbuaa=_byte1_vwuz1
lda {z1}+1
//FRAGMENT vbuxx=_byte1_vwuz1
ldx {z1}+1
//FRAGMENT vbuaa=vbum1_rol_5
lda {m1}
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbum1_rol_5
lda {m1}
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbum1_rol_5
lda {m1}
asl
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuxx_rol_5
txa
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuxx_rol_5
txa
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuxx_rol_5
txa
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuxx_rol_5
txa
asl
asl
asl
asl
asl
tay
//FRAGMENT vbum1=vbuyy_rol_5
tya
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuyy_rol_5
tya
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuyy_rol_5
tya
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuyy_rol_5
tya
asl
asl
asl
asl
asl
tay
//FRAGMENT vbuaa=pbuc1_derefidx_vbum1_band_vbuc2
lda #{c2}
ldy {m1}
and {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_band_vbuc2
lda #{c2}
ldx {m1}
and {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_band_vbuc2
lda #{c2}
ldy {m1}
and {c1},y
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuaa_band_vbuc2
tax
lda #{c2}
and {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
tay
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
tay
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_band_vbuaa
ldy {m1}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_band_vbuxx
ldy {m1}
txa
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_band_vbuyy
tya
ldy {m1}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbum1
lda {c1},x
and {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbuaa
and {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbuxx
txa
and {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbuyy
tya
and {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbum1
lda {c1},y
and {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbuaa
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbuxx
txa
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbuyy
tya
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_bor_vbuc2
tay
lda #{c2}
ora {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_bor_vbuc2
lda #{c2}
ora {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_bor_vbuc2
lda #{c2}
ora {c1},y
sta {c1},y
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
//FRAGMENT vbuxx_lt_vbum1_then_la1
cpx {m1}
bcc {la1}
//FRAGMENT vbum1=vbuaa_rol_7
asl
asl
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuaa_rol_7
asl
asl
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuaa_rol_7
asl
asl
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuaa_rol_7
asl
asl
asl
asl
asl
asl
asl
tay
//FRAGMENT pbuc1_derefidx_vbuxx=vwum1
lda {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vwum1
lda {m1}
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbum1=vbsxx
ldy {m1}
txa
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbum1=vbsyy
tya
ldy {m1}
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuxx=vbsm1
lda {m1}
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuxx=vbsxx
txa
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuxx=vbsyy
tya
sta {c1},x
//FRAGMENT pbsc1_derefidx_vbuyy=vbsm1
lda {m1}
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuyy=vbsxx
txa
sta {c1},y
//FRAGMENT pbsc1_derefidx_vbuyy=vbsyy
tya
sta {c1},y
//FRAGMENT vbuaa=_deref_pbuc1_plus_1
lda {c1}
inc
//FRAGMENT vbuxx=_deref_pbuc1_plus_1
ldx {c1}
inx
//FRAGMENT 0_neq_pwuc1_derefidx_vbuaa_then_la1
tay
lda {c1}+1,y
ora {c1},y
bne {la1}
//FRAGMENT 0_neq_pwuc1_derefidx_vbuxx_then_la1
lda {c1}+1,x
ora {c1},x
bne {la1}
//FRAGMENT 0_neq_pwuc1_derefidx_vbuyy_then_la1
lda {c1}+1,y
ora {c1},y
bne {la1}
//FRAGMENT vwum1=_word_vbuaa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=pbuc1_derefidx_vbuxx
lda {c1},x
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vboaa=vbum1_neq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
//FRAGMENT vboxx=vbum1_neq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
tax
//FRAGMENT vboyy=vbum1_neq_vbuc1
lda {m1}
eor #{c1}
beq !+
lda #1
!:
tay
//FRAGMENT vbom1=vbuaa_neq_vbuc1
eor #{c1}
beq !+
lda #1
!:
sta {m1}
//FRAGMENT vboaa=vbuaa_neq_vbuc1
eor #{c1}
beq !+
lda #1
!:
//FRAGMENT vboxx=vbuaa_neq_vbuc1
eor #{c1}
beq !+
lda #1
!:
tax
//FRAGMENT vboyy=vbuaa_neq_vbuc1
eor #{c1}
beq !+
lda #1
!:
tay
//FRAGMENT vbom1=vbuxx_neq_vbuc1
lda #0
cpx #{c1}
beq !+
lda #1
!:
sta {m1}
//FRAGMENT vboaa=vbuxx_neq_vbuc1
lda #0
cpx #{c1}
beq !+
lda #1
!:
//FRAGMENT vboxx=vbuxx_neq_vbuc1
lda #0
cpx #{c1}
beq !+
lda #1
!:
tax
//FRAGMENT vboyy=vbuxx_neq_vbuc1
lda #0
cpx #{c1}
beq !+
lda #1
!:
tay
//FRAGMENT vbom1=vbuyy_neq_vbuc1
lda #0
cpy #{c1}
beq !+
lda #1
!:
sta {m1}
//FRAGMENT vboaa=vbuyy_neq_vbuc1
lda #0
cpy #{c1}
beq !+
lda #1
!:
//FRAGMENT vboxx=vbuyy_neq_vbuc1
lda #0
cpy #{c1}
beq !+
lda #1
!:
tax
//FRAGMENT vboyy=vbuyy_neq_vbuc1
lda #0
cpy #{c1}
beq !+
lda #1
!:
tay
//FRAGMENT pwuc1_derefidx_vbuxx_neq_vwuz1_then_la1
lda {z1}+1
cmp {c1}+1,x
bne {la1}
lda {z1}
cmp {c1},x
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuyy_neq_vwuz1_then_la1
lda {z1}+1
cmp {c1}+1,y
bne {la1}
lda {z1}
cmp {c1},y
bne {la1}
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
//FRAGMENT pbuc1_derefidx_vbuxx_eq_vbuxx_then_la1
lda {c1},x
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_vbuyy_then_la1
lda {c1},y
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_minus_vwum1
tay
lda {c1},y
sec
sbc {m1}
sta {c1},y
lda {c1}+1,y
sbc {m1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_minus_vwum1
lda {c1},x
sec
sbc {m1}
sta {c1},x
lda {c1}+1,x
sbc {m1}+1
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_minus_vwum1
lda {c1},y
sec
sbc {m1}
sta {c1},y
lda {c1}+1,y
sbc {m1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_plus_vwum1
lda {c1},x
clc
adc {m1}
sta {c1},x
lda {c1}+1,x
adc {m1}+1
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_plus_vwum1
lda {c1},y
clc
adc {m1}
sta {c1},y
lda {c1}+1,y
adc {m1}+1
sta {c1}+1,y
//FRAGMENT vwum1=pbuc1_derefidx_vbuaa_word_pbuc2_derefidx_vbuaa
tay
lda {c1},y
sta {m1}+1
lda {c2},y
sta {m1}
//FRAGMENT vwum1=pbuc1_derefidx_vbuxx_word_pbuc2_derefidx_vbuxx
lda {c1},x
sta {m1}+1
lda {c2},x
sta {m1}
//FRAGMENT vwum1=pbuc1_derefidx_vbuyy_word_pbuc2_derefidx_vbuyy
lda {c1},y
sta {m1}+1
lda {c2},y
sta {m1}
//FRAGMENT vbuaa=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
//FRAGMENT vbuxx=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
tax
//FRAGMENT vbuyy=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
tay
//FRAGMENT vbuaa=_byte0_pbuz1
lda {z1}
//FRAGMENT vbuxx=_byte0_pbuz1
ldx {z1}
//FRAGMENT vbuz1=_neg_vbuaa
eor #$ff
clc
adc #$01
sta {z1}
//FRAGMENT vbuz1=_neg_vbuxx
dex
txa
eor #$ff
sta {z1}
//FRAGMENT vbuz1=_neg_vbuyy
dey
tya
eor #$ff
sta {z1}
//FRAGMENT vbuaa=_byte1_pbuz1
lda {z1}+1
//FRAGMENT vbuxx=_byte1_pbuz1
ldx {z1}+1
//FRAGMENT pwuc1_derefidx_vbuaa_eq_vwuc2_then_la1
tay
lda {c1},y
cmp #<{c2}
bne !+
lda {c1}+1,y
cmp #>{c2}
beq {la1}
!:
//FRAGMENT pwuc1_derefidx_vbuxx_eq_vwuc2_then_la1
lda {c1},x
cmp #<{c2}
bne !+
lda {c1}+1,x
cmp #>{c2}
beq {la1}
!:
//FRAGMENT pwuc1_derefidx_vbuyy_eq_vwuc2_then_la1
lda {c1},y
cmp #<{c2}
bne !+
lda {c1}+1,y
cmp #>{c2}
beq {la1}
!:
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
//FRAGMENT pbuc1_derefidx_vbuaa=_dec_pbuc1_derefidx_vbuaa
tax
dec {c1},x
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
//FRAGMENT vwuz1=_word_vbuaa
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=_word_vbuxx
txa
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=_word_vbuyy
tya
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vbuaa_eq_0_then_la1
cmp #0
beq {la1}
//FRAGMENT pwuc1_derefidx_vbuaa=_dec_pwuc1_derefidx_vbuaa
tax
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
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
//FRAGMENT pbuz1_derefidx_vbuc1=vbuaa
ldy #{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbuxx
ldy #{c1}
txa
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuc1=vbuyy
tya
ldy #{c1}
sta ({z1}),y
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1_band_vbuc2
lda #{c2}
ldy #{c1}
and ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1_band_vbuc2
lda #{c2}
ldy #{c1}
and ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1_band_vbuc2
lda #{c2}
ldy #{c1}
and ({z1}),y
tay
//FRAGMENT pssz1=qssz2_derefidx_vbuaa
tay
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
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
//FRAGMENT vbum1_neq_vbuxx_then_la1
cpx {m1}
bne {la1}
//FRAGMENT vwum1=vbum2_word_pbuc1_derefidx_vbuxx
lda {m2}
sta {m1}+1
lda {c1},x
sta {m1}
//FRAGMENT vwum1=vbum2_word_pbuc1_derefidx_vbuyy
lda {m2}
sta {m1}+1
lda {c1},y
sta {m1}
//FRAGMENT vwum1=vbuaa_word_pbuc1_derefidx_vbum2
ldy {m2}
sta {m1}+1
lda {c1},y
sta {m1}
//FRAGMENT vwum1=vbuaa_word_pbuc1_derefidx_vbuxx
sta {m1}+1
lda {c1},x
sta {m1}
//FRAGMENT vwum1=vbuaa_word_pbuc1_derefidx_vbuyy
sta {m1}+1
lda {c1},y
sta {m1}
//FRAGMENT vwum1=vbuxx_word_pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
stx {m1}+1
sta {m1}
//FRAGMENT vwum1=vbuxx_word_pbuc1_derefidx_vbuxx
lda {c1},x
stx {m1}+1
sta {m1}
//FRAGMENT vwum1=vbuxx_word_pbuc1_derefidx_vbuyy
lda {c1},y
stx {m1}+1
sta {m1}
//FRAGMENT vwum1=vbuyy_word_pbuc1_derefidx_vbum2
ldx {m2}
lda {c1},x
sty {m1}+1
sta {m1}
//FRAGMENT vwum1=vbuyy_word_pbuc1_derefidx_vbuxx
lda {c1},x
sty {m1}+1
sta {m1}
//FRAGMENT vwum1=vbuyy_word_pbuc1_derefidx_vbuyy
lda {c1},y
sty {m1}+1
sta {m1}
//FRAGMENT vbum1_neq_vbuaa_then_la1
cmp {m1}
bne {la1}
//FRAGMENT _deref_pbuz1=vbuaa
ldy #0
sta ({z1}),y
//FRAGMENT vbum1=pbuc1_derefidx_vbuxx_ror_5
lda {c1},x
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy_ror_5
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbuxx=pbuc1_derefidx_vbum1_ror_5
ldx {m1}
lda {c1},x
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_ror_5
lda {c1},x
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_ror_5
lda {c1},y
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbum1_ror_5
ldy {m1}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_ror_5
lda {c1},x
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_ror_5
lda {c1},y
lsr
lsr
lsr
lsr
lsr
tay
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
//FRAGMENT qssz1_derefidx_vbuxx=pssz2
txa
tay
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
//FRAGMENT vbuaa=pbuz1_derefidx_vbuc1_plus__deref_pbuc2
lda {c2}
ldy #{c1}
clc
adc ({z1}),y
//FRAGMENT vbuxx=pbuz1_derefidx_vbuc1_plus__deref_pbuc2
lda {c2}
ldy #{c1}
clc
adc ({z1}),y
tax
//FRAGMENT vbuyy=pbuz1_derefidx_vbuc1_plus__deref_pbuc2
lda {c2}
ldy #{c1}
clc
adc ({z1}),y
tay
//FRAGMENT vbuaa=_byte2_vdum1
lda {m1}+2
//FRAGMENT vbuxx=_byte2_vdum1
ldx {m1}+2
//FRAGMENT vbum1=vbuaa_rol_5
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbuaa_rol_5
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuaa_rol_5
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuaa_rol_5
asl
asl
asl
asl
asl
tay
//FRAGMENT vbom1=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
sta {m1}
//FRAGMENT vboaa=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
//FRAGMENT vboxx=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
tax
//FRAGMENT vboyy=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
tay
//FRAGMENT pbuz1_derefidx_vbum2=vbuxx
ldy {m2}
txa
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vbuyy
tya
ldy {m2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuxx=vbum2
txa
tay
lda {m2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuxx=vbuxx
txa
tay
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuxx=vbuyy
stx $ff
tya
ldy $ff
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuyy=vbum2
lda {m2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuyy=vbuxx
txa
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuyy=vbuyy
tya
sta ({z1}),y
//FRAGMENT vbuaa=_deref_pbuc1_minus__deref_pbuc2
lda {c1}
sec
sbc {c2}
//FRAGMENT vbuxx=_deref_pbuc1_minus__deref_pbuc2
lda {c1}
sec
sbc {c2}
tax
//FRAGMENT vbuyy=_deref_pbuc1_minus__deref_pbuc2
lda {c1}
sec
sbc {c2}
tay
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbuaa=_inc_pwuc1_derefidx_vbuaa
tax
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT vbuxx_ge__deref_pbuc1_then_la1
cpx {c1}
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuaa=vbuxx
tay
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuyy
tax
tya
sta {c1},x
//FRAGMENT vbsm1=vbsxx
stx {m1}
//FRAGMENT vbom1=vboxx
txa
sta {m1}
//FRAGMENT vbom1=vboyy
tya
sta {m1}
//FRAGMENT vboaa=vbom1
lda {m1}
//FRAGMENT vboaa=vboxx
txa
//FRAGMENT vboaa=vboyy
tya
//FRAGMENT vboxx=vbom1
ldx {m1}
//FRAGMENT vbuxx_lt__deref_pbuc1_then_la1
cpx {c1}
bcc {la1}
//FRAGMENT vbuxx=vbum1_minus_1
ldx {m1}
dex
//FRAGMENT vbuyy=vbum1_minus_1
lda {m1}
tay
dey
//FRAGMENT vbuxx=vbuc1
ldx #{c1}
//FRAGMENT vbuxx=_inc_vbuxx
inx
//FRAGMENT vbuaa=vbuc1
lda #{c1}
//FRAGMENT vbum1=vbuyy
sty {m1}
//FRAGMENT vbuyy=vbuc1
ldy #{c1}
//FRAGMENT vbuyy=_deref_pbuc1
ldy {c1}
//FRAGMENT vbuaa=vbuxx
txa
//FRAGMENT vbuaa=vbuyy
tya
//FRAGMENT vbuxx=vbuaa
tax
//FRAGMENT vbuxx=vbuyy
tya
tax
//FRAGMENT vbuyy=vbum1
ldy {m1}
//FRAGMENT vbuyy=vbuaa
tay
//FRAGMENT vbuyy=vbuxx
txa
tay
//FRAGMENT vbuyy=vbuz1
ldy {z1}
//FRAGMENT vbuz1=vbuyy
sty {z1}
//FRAGMENT 0_eq_vbuyy_then_la1
cpy #0
beq {la1}
//FRAGMENT vbuyy=_byte1_pbuz1
ldy {z1}+1
//FRAGMENT vbuyy_neq_vbuc1_then_la1
cpy #{c1}
bne {la1}
//FRAGMENT vbuaa_neq_vbum1_then_la1
cmp {m1}
bne {la1}
//FRAGMENT vbuyy_neq_vbum1_then_la1
cpy {m1}
bne {la1}
//FRAGMENT vbum1_neq_vbuyy_then_la1
cpy {m1}
bne {la1}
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
//FRAGMENT vbuaa_neq_vbuxx_then_la1
tay
stx $ff
cpy $ff
bne {la1}
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy
ldx {c1},y
//FRAGMENT vbuyy_neq_vbuxx_then_la1
stx $ff
cpy $ff
bne {la1}
//FRAGMENT vbuaa_neq_vbuyy_then_la1
tax
stx $ff
cpy $ff
bne {la1}
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx
ldy {c1},x
//FRAGMENT vbuxx_neq_vbuyy_then_la1
stx $ff
cpy $ff
bne {la1}
//FRAGMENT pbuc1_derefidx_vbuxx=vbuaa
sta {c1},x
//FRAGMENT vbuyy=_byte1_vwuz1
ldy {z1}+1
//FRAGMENT 0_neq_vbuyy_then_la1
cpy #0
bne {la1}
//FRAGMENT _deref_pbuc1=vbuxx
stx {c1}
//FRAGMENT vbuyy=_byte0_vwuz1
ldy {z1}
//FRAGMENT _deref_pbuc1=vbuyy
sty {c1}
//FRAGMENT vbuyy=_byte1_vwum1
ldy {m1}+1
//FRAGMENT pbuc1_derefidx_vbuyy=vbuaa
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbuyy=_inc_pwuc1_derefidx_vbuyy
tya
tax
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT vbuyy=_byte0_vwum1
ldy {m1}
//FRAGMENT vbuyy=vwum1
ldy {m1}
//FRAGMENT vbuyy=_byte2_vdum1
ldy {m1}+2
//FRAGMENT vwum1=vbuyy_word_vbuc1
lda #{c1}
sty {m1}+1
sta {m1}
//FRAGMENT pbuc1_derefidx_vbuyy=_dec_pbuc1_derefidx_vbuyy
tya
tax
dec {c1},x
//FRAGMENT vbuyy_eq_0_then_la1
cpy #0
beq {la1}
//FRAGMENT vbuyy_eq_vbuc1_then_la1
cpy #{c1}
beq {la1}
//FRAGMENT vbuyy=_deref_pbuc1_plus_1
ldy {c1}
iny
//FRAGMENT vboxx=vboaa
tax
//FRAGMENT vboyy=vboaa
tay
//FRAGMENT vboyy_then_la1
cpy #0
bne {la1}
//FRAGMENT vboyy=vbom1
ldy {m1}
//FRAGMENT vbuyy_lt_vbuc1_then_la1
cpy #{c1}
bcc {la1}
//FRAGMENT vbuyy=_inc_vbuyy
iny
//FRAGMENT vbuyy=_byte_vwum1
ldy {m1}
//FRAGMENT vbuyy_neq_0_then_la1
cpy #0
bne {la1}
//FRAGMENT vboxx=vboyy
tya
tax
//FRAGMENT vbuyy=vbum1_plus_1
ldy {m1}
iny
//FRAGMENT vbuyy_lt__deref_pbuc1_then_la1
cpy {c1}
bcc {la1}
//FRAGMENT vbuxx=_dec_vbuxx
dex
//FRAGMENT vbuyy=_dec_vbuyy
dey
//FRAGMENT vwum1=vwum1_ror_vbuyy
!:
lsr {m1}+1
ror {m1}
dey
bne !-
!e:
//FRAGMENT vbum1=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
//FRAGMENT vbuxx=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
tay
//FRAGMENT vbum1=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
//FRAGMENT vbuxx=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
tay
//FRAGMENT vbuyy=vwuz1
ldy {z1}
//FRAGMENT vbuyy_ge_vbuc1_then_la1
cpy #{c1}
bcs {la1}
//FRAGMENT vbuyy=_byte0_pbuz1
ldy {z1}
//FRAGMENT vbuxx_eq_vbuz1_then_la1
cpx {z1}
beq {la1}
//FRAGMENT vboaa=vboz1
lda {z1}
//FRAGMENT vboyy=vboz1
ldy {z1}
//FRAGMENT vbum1=vbuaa_minus_1
sec
sbc #1
sta {m1}
//FRAGMENT vbuaa=vbuaa_minus_1
sec
sbc #1
//FRAGMENT vbuxx=vbuaa_minus_1
tax
dex
//FRAGMENT vbuyy=vbuaa_minus_1
tay
dey
//FRAGMENT vboyy=vboxx
txa
tay
//FRAGMENT vbuyy=_deref_pwuc1
ldy {c1}
//FRAGMENT vbuyy=_byte0_vwsm1
ldy {m1}
//FRAGMENT vbuyy=_byte1_vwsm1
ldy {m1}+1
//FRAGMENT vbuyy_ge__deref_pbuc1_then_la1
cpy {c1}
bcs {la1}
//FRAGMENT vwsm1=vwsm1_rol_vbuyy
beq !e+
!:
asl {m1}
rol {m1}+1
dey
bne !-
!e:
//FRAGMENT vbsm1=vbsyy
sty {m1}
//FRAGMENT vwum1=vwum1_plus_pbuc1_derefidx_vbuxx
lda {c1},x
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vbum1=vbum1_bor_vbuaa
ora {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_rol_vbuxx
cpx #0
beq !e+
!:
asl {m1}
rol {m1}+1
dex
bne !-
!e:
//FRAGMENT vbum1=vbuaa_bor_vbum1
ora {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_vbuaa
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vbum1=_inc_vbum2
lda {m2}
inc
sta {m1}
//FRAGMENT pbuz1_neq_pbuc1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum2
ldx {m2}
lda {c1},x
ldx {m1}
sta {c1},x
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum2
NO_SYNTHESIS
//FRAGMENT vbuz1=_byte1_vwuz2
lda {z2}+1
sta {z1}
//FRAGMENT _deref_pbuc1=vbuz1
lda {z1}
sta {c1}
//FRAGMENT vbuz1=_byte0_vwuz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
sta {z1}
//FRAGMENT vbuz1=_byte0__deref_pwuc1
lda {c1}
sta {z1}
//FRAGMENT vbuz1=_byte1__deref_pwuc1
lda {c1}+1
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuc1
lda #{c1}
ora {z2}
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_rol_1
lda {c1}
asl
sta {z1}
//FRAGMENT vbuz1=vbuz2_rol_1
lda {z2}
asl
sta {z1}
//FRAGMENT vwuz1=pwuc1_derefidx_vbuz2_plus_vbuz3
lda {z3}
ldy {z2}
clc
adc {c1},y
sta {z1}
lda {c1}+1,y
adc #0
sta {z1}+1
//FRAGMENT _deref_pwuc1=vwuz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbuz1
ldy {z1}
lda {c2},y
sta {c1}
lda {c2}+1,y
sta {c1}+1
//FRAGMENT vwuz1=vbuz2
lda {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vbuz1=vbuz2_ror_7
lda {z2}
rol
rol
and #$01
sta {z1}
//FRAGMENT vwuz1=vbuz2_word_vbuc1
lda #{c1}
ldy {z2}
sty {z1}+1
sta {z1}
//FRAGMENT vbuz1=vbuz2_ror_4
lda {z2}
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbuz1
ldy {z1}
lda {c2},y
sta {c1}
//FRAGMENT vbuz1=vbuz2_ror_6
lda {z2}
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vboz1=vbum2_eq_vbuc1
lda {m2}
eor #{c1}
beq !+
lda #1
!:
eor #1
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
//FRAGMENT vbuz1=vbuz2_minus_1
ldx {z2}
dex
stx {z1}
//FRAGMENT pwuc1_derefidx_vbuz1=vwuz2
ldy {z1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT _stackpushbyte_=vbuz1
lda {z1}
pha
//FRAGMENT pwuc1_derefidx_vbuz1_eq_vwuc2_then_la1
ldy {z1}
lda {c1},y
cmp #<{c2}
bne !+
lda {c1}+1,y
cmp #>{c2}
beq {la1}
!:
//FRAGMENT vwuz1=pwuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=vbuz2_rol_3
lda {z2}
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuz2_plus_2
lda {z2}
clc
adc #2
sta {z1}
//FRAGMENT vbuz1=_deref_pbuc1_plus_1
lda {c1}
inc
sta {z1}
//FRAGMENT vbuz1_le__deref_pbuc1_then_la1
lda {c1}
cmp {z1}
bcs {la1}
//FRAGMENT _deref_pbuz1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
ldy #0
sta ({z1}),y
//FRAGMENT vbuz1_ge_vbuz2_then_la1
lda {z1}
cmp {z2}
bcs {la1}
//FRAGMENT vbsz1=_sbyte_vwuz2
lda {z2}
sta {z1}
//FRAGMENT vbsz1=_inc_vbsz1
inc {z1}
//FRAGMENT vbsz1=vbsz2_minus_vbsz3
lda {z2}
sec
sbc {z3}
sta {z1}
//FRAGMENT vbsz1_ge_0_then_la1
lda {z1}
cmp #0
bpl {la1}
//FRAGMENT vbsz1=vbsc1
lda #{c1}
sta {z1}
//FRAGMENT 0_neq_vbsz1_then_la1
lda {z1}
cmp #0
bne {la1}
//FRAGMENT vbuz1=vwuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1_neq_vbuz2_then_la1
lda {z1}
cmp {z2}
bne {la1}
//FRAGMENT pwuc1_derefidx_vbuz1_neq_vwuc2_then_la1
ldy {z1}
lda {c1}+1,y
cmp #>{c2}
bne {la1}
lda {c1},y
cmp #<{c2}
bne {la1}
//FRAGMENT vbuz1=_inc_vbuz2
lda {z2}
inc
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz2
ldx {z2}
lda {c1},x
ldx {z1}
sta {c1},x
//FRAGMENT pwuc1_derefidx_vbuz1=pwuc1_derefidx_vbuz2
NO_SYNTHESIS
//FRAGMENT pwuc1_derefidx_vbuz1=vwuc2
ldy {z1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT vbuz1_lt_vbum2_then_la1
lda {z1}
cmp {m2}
bcc {la1}
//FRAGMENT vbuz1=_dec_vbuz2
ldy {z2}
dey
sty {z1}
//FRAGMENT vbuz1=vbuz1_minus_vbuz2
lda {z1}
sec
sbc {z2}
sta {z1}
//FRAGMENT vbuz1_lt_vbuz2_then_la1
lda {z1}
cmp {z2}
bcc {la1}
//FRAGMENT vbuz1=_byte_vwuz2
lda {z2}
sta {z1}
//FRAGMENT vwuz1=pwuz2_derefidx_vbuz3
ldy {z3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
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
//FRAGMENT vbuz1=vbuz1_rol_1
asl {z1}
//FRAGMENT vbsz1=vbsz2_minus_vbsz1
lda {z2}
sec
sbc {z1}
sta {z1}
//FRAGMENT vbuz1=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
sta {z1}
//FRAGMENT vbuz1=vbuz1_ror_4
lda {z1}
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuz1_minus_1
dec {z1}
//FRAGMENT vbuz1=vbuz1_rol_3
lda {z1}
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuz1_plus_2
lda {z1}
clc
adc #2
sta {z1}
//FRAGMENT vbuz1=vbuz1_ror_6
lda {z1}
rol
rol
rol
and #$03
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
//FRAGMENT vbum1_neq_vbuz2_then_la1
lda {m1}
cmp {z2}
bne {la1}
//FRAGMENT vbuz1=vbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
//FRAGMENT vbuz1=vbuz2_ror_3
lda {z2}
lsr
lsr
lsr
sta {z1}
//FRAGMENT pwuc1_derefidx_vbuz1_neq_vwuz2_then_la1
ldy {z1}
lda {z2}+1
cmp {c1}+1,y
bne {la1}
lda {z2}
cmp {c1},y
bne {la1}
//FRAGMENT pwuz1_derefidx_vbuz2=vwuz3
ldy {z2}
lda {z3}
sta ({z1}),y
iny
lda {z3}+1
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuz2=vwuc1
ldy {z2}
lda #<{c1}
sta ({z1}),y
iny
lda #>{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbuz2=vbuc1
lda #{c1}
ldy {z2}
sta ({z1}),y
//FRAGMENT vwuz1=pwuz1_derefidx_vbuz2
ldy {z2}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vbuz1=vwuc1
lda #<{c1}
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuz2_then_la1
ldy {z1}
lda {c1},y
cmp {z2}
beq {la1}
//FRAGMENT vwuz1=vbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_1
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT vwuz1_lt_vbuc1_then_la1
lda {z1}+1
bne !+
lda {z1}
cmp #{c1}
bcc {la1}
!:
//FRAGMENT vwuz1=vwum2_rol_7
lda {m2}+1
lsr
lda {m2}
ror
sta {z1}+1
lda #0
ror
sta {z1}
//FRAGMENT vwum1=vwum1_bxor_vwuz2
lda {m1}
eor {z2}
sta {m1}
lda {m1}+1
eor {z2}+1
sta {m1}+1
//FRAGMENT vwuz1=vwum2_ror_9
lda {m2}+1
lsr
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwum2_rol_8
lda {m2}
sta {z1}+1
lda #0
sta {z1}
//FRAGMENT pbuz1_derefidx_vbuz2=vbum3
lda {m3}
ldy {z2}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vbuz3
lda {z3}
ldy {m2}
sta ({z1}),y
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=vbuc3
lda #{c3}
ldy {c2}
sta {c1},y
//FRAGMENT vwuz1=vwuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_band_vbuc1
lda #{c1}
and {z1}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_band_vwuc1
lda {z2}
and #<{c1}
sta {z1}
lda {z2}+1
and #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_band_vwuc1
lda {z1}
and #<{c1}
sta {z1}
lda {z1}+1
and #>{c1}
sta {z1}+1
//FRAGMENT vbom1=vbum2_ge_vbuc1
NO_SYNTHESIS
//FRAGMENT vbom1=vbum2_ge_vbsc1
NO_SYNTHESIS
//FRAGMENT vbom1=vbum2_ge_vwuc1
NO_SYNTHESIS
//FRAGMENT vbom1=vbum2_ge_vwsc1
NO_SYNTHESIS
//FRAGMENT vbom1=vbum2_ge_vduc1
NO_SYNTHESIS
//FRAGMENT vbom1=vbum2_ge_vdsc1
NO_SYNTHESIS
//FRAGMENT pwuz1_derefidx_vbum2=vwuc1
ldy {m2}
lda #<{c1}
sta ({z1}),y
iny
lda #>{c1}
sta ({z1}),y
//FRAGMENT pbuz1_derefidx_vbum2=vbuc1
lda #{c1}
ldy {m2}
sta ({z1}),y
//FRAGMENT pbuc1_derefidx_vbum1_eq_vbum2_then_la1
ldy {m1}
lda {c1},y
cmp {m2}
beq {la1}
//FRAGMENT vbuz1=_byte0_vwum2
lda {m2}
sta {z1}
//FRAGMENT vbuz1=_byte0_vwsm2
lda {m2}
sta {z1}
//FRAGMENT vbuz1=vbuc1_bor_vbum2
lda #{c1}
ora {m2}
sta {z1}
//FRAGMENT vwuz1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {z1}
lda {m2}+1
and #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_ror_4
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
lsr {z1}+1
ror {z1}
//FRAGMENT vwuz1_le_vwuz2_then_la1
lda {z1}+1
cmp {z2}+1
bne !+
lda {z1}
cmp {z2}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwuz1=vwuz1_plus_1
inc {z1}
bne !+
inc {z1}+1
!:
//FRAGMENT vwuz1=vwuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbuz1=vbuz1_plus_vbuz2
lda {z1}
clc
adc {z2}
sta {z1}
//FRAGMENT vwuz1=vwuz1_ror_4
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
//FRAGMENT vboz1=vbum2_ge_vbuc1
NO_SYNTHESIS
//FRAGMENT vboz1=vbum2_ge_vbsc1
NO_SYNTHESIS
//FRAGMENT vboz1=vbum2_ge_vwuc1
NO_SYNTHESIS
//FRAGMENT vboz1=vbum2_ge_vwsc1
NO_SYNTHESIS
//FRAGMENT vboz1=vbum2_ge_vduc1
NO_SYNTHESIS
//FRAGMENT vboz1=vbum2_ge_vdsc1
NO_SYNTHESIS
//FRAGMENT vwuz1_le_vwum2_then_la1
lda {z1}+1
cmp {m2}+1
bne !+
lda {z1}
cmp {m2}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwum1=_deref_pwum2
lda {m2}
sta $fe
lda {m2}+1
sta $ff
ldy #0
lda ($fe),y
sta {m1}
iny
lda ($fe),y
sta {m1}+1
//FRAGMENT _deref_pbum1=vbuc1
lda #{c1}
ldy {m1}
sty $fe
ldy {m1}+1
sty $ff
ldy #0
sta ($fe),y
//FRAGMENT vbum1_lt__deref_pbum2_then_la1
ldy {m2}
sty $fe
ldy {m2}+1
sty $ff
ldy #0
lda ($fe),y
cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT _deref_qssc1=qssm1_derefidx_vbuc2
NO_SYNTHESIS
//FRAGMENT _deref_qssc1=qssm1_derefidx_vbsc2
NO_SYNTHESIS
//FRAGMENT _deref_qssc1=qssm1_derefidx_vwuc2
NO_SYNTHESIS
//FRAGMENT _deref_qssc1=qssm1_derefidx_vwsc2
NO_SYNTHESIS
//FRAGMENT _deref_qssc1=qssm1_derefidx_vduc2
NO_SYNTHESIS
//FRAGMENT _deref_qssc1=qssm1_derefidx_vdsc2
NO_SYNTHESIS
//FRAGMENT vbuz1_eq_0_then_la1
lda {z1}
beq {la1}
//FRAGMENT vwuz1=vwuz2_plus_pbuc1_derefidx_vbuz3
ldy {z3}
lda {c1},y
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vwuz1_gt_vwuz2_then_la1
lda {z2}+1
cmp {z1}+1
bcc {la1}
bne !+
lda {z2}
cmp {z1}
bcc {la1}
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
//FRAGMENT vbum1=vbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {m1}
//FRAGMENT vbuz1_le_vbuz2_then_la1
lda {z2}
cmp {z1}
bcs {la1}
//FRAGMENT vbuz1=vbuz1_plus_1
inc {z1}
//FRAGMENT vwuz1=vwuz1_plus_pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbum1=vbum2_band_vwuc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum2_band_vwsc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum2_band_vduc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum2_band_vdsc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum1_band_vwuc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum1_band_vwsc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum1_band_vduc1
NO_SYNTHESIS
//FRAGMENT vbum1=vbum1_band_vdsc1
NO_SYNTHESIS
//FRAGMENT vbum1=vwuc1
lda #<{c1}
sta {m1}
//FRAGMENT vbuz1=vbuz2_band_vwuc1
NO_SYNTHESIS
//FRAGMENT vbuz1=vbuz2_band_vwsc1
NO_SYNTHESIS
//FRAGMENT vbuz1=vbuz2_band_vduc1
NO_SYNTHESIS
//FRAGMENT vbuz1=vbuz2_band_vdsc1
NO_SYNTHESIS
//FRAGMENT pprz1=pprc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbuz1_gt_0_then_la1
lda {z1}
bne {la1}
//FRAGMENT call__deref_pprz1
jsr {la1}
{la1}: @outside_flow
jmp ({z1})  @outside_flow
//FRAGMENT vbsz1=vbsc1_minus_vbsz2
lda #{c1}
sec
sbc {z2}
sta {z1}
//FRAGMENT _stackpushbyte_=vbuc1
lda #{c1}
pha
//FRAGMENT vbuz1_le_vbuc1_then_la1
lda #{c1}
cmp {z1}
bcs {la1}
//FRAGMENT vbuz1=vbuz1_band_vwuc1
NO_SYNTHESIS
//FRAGMENT vbuz1=vbuz1_band_vwsc1
NO_SYNTHESIS
//FRAGMENT vbuz1=vbuz1_band_vduc1
NO_SYNTHESIS
//FRAGMENT vbuz1=vbuz1_band_vdsc1
NO_SYNTHESIS
//FRAGMENT vbsz1=vbsc1_minus_vbsz1
lda #{c1}
sec
sbc {z1}
sta {z1}
//FRAGMENT _deref_pssc1=_memset_vwuc2
lda #<{c1}
sta $fe
lda #>{c1}
sta $ff
lda #0
tay
tax
!n:
sta ($fe),y
iny
cpy #$ff
bne !+
inc $ff
inx
!:
cpy #<{c2}
bne !n-
cpx #>{c2}
bne !n-
//FRAGMENT vbsz1=_sbyte_vwum2
lda {m2}
sta {z1}
//FRAGMENT vbum1_gt_0_then_la1
lda {m1}
bne {la1}
//FRAGMENT vbsm1=vbsc1_minus_vbsm2
lda #{c1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vbum1_le_vbuc1_then_la1
lda #{c1}
cmp {m1}
bcs {la1}
//FRAGMENT vbsm1=vbsc1_minus_vbsm1
lda #{c1}
sec
sbc {m1}
sta {m1}
