//KICKC FRAGMENT CACHE 16e1e4ae6e 16e1e4d73a
//FRAGMENT vbuz1=vbuc1
lda #{c1}
sta {z1}
//FRAGMENT vbum1=_deref_pbuc1
lda {c1}
sta {m1}
//FRAGMENT vbum1=vbuc1
lda #{c1}
sta {m1}
//FRAGMENT vbum1_lt__deref_pbuc1_then_la1
lda {m1}
cmp {c1}
bcc {la1}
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
//FRAGMENT vbum1=_stackidxbyte_vbuc1
tsx
lda STACK_BASE+{c1},x
sta {m1}
//FRAGMENT vwum1=_deref_pwuc1
lda {c1}
sta {m1}
lda {c1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_plus__deref_pwuc1
lda {m2}
clc
adc {c1}
sta {m1}
lda {m2}+1
adc {c1}+1
sta {m1}+1
//FRAGMENT vbum1=_deref_pbuc1_rol_1
lda {c1}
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
//FRAGMENT _deref_pbuc1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {c1}
//FRAGMENT vbum1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {m1}
//FRAGMENT _deref_pbuc1=_inc__deref_pbuc1
inc {c1}
//FRAGMENT vbum1=pbuc1_derefidx_(_deref_pbuc2)
ldy {c2}
lda {c1},y
sta {m1}
//FRAGMENT 0_neq_vbum1_then_la1
lda {m1}
bne {la1}
//FRAGMENT vwum1=_word__deref_pbuc1
lda {c1}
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
//FRAGMENT _deref_pbuc1_neq__deref_pbuc2_then_la1
lda {c1}
cmp {c2}
bne {la1}
//FRAGMENT vwum1=vwuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vbum1=vbum2
lda {m2}
sta {m1}
//FRAGMENT 0_eq_vbum1_then_la1
lda {m1}
beq {la1}
//FRAGMENT vwum1=vwum2_band_vwuc1
lda {m2}
and #<{c1}
sta {m1}
lda {m2}+1
and #>{c1}
sta {m1}+1
//FRAGMENT vwum1_lt_vbuc1_then_la1
lda {m1}+1
bne !+
lda {m1}
cmp #{c1}
bcc {la1}
!:
//FRAGMENT vwum1=vbuc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum2_rol_1
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
//FRAGMENT pwuz1=pwuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT 0_eq__deref_pwuz1_then_la1
ldy #0
lda ({z1}),y
iny
ora ({z1}),y
beq {la1}
//FRAGMENT vwum1=vwum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT 0_neq_vwum1_then_la1
lda {m1}
ora {m1}+1
bne {la1}
//FRAGMENT vwum1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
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
//FRAGMENT _deref_pwuz1=vbuc1
lda #{c1}
ldy #0
sta ({z1}),y
tya
iny
sta ({z1}),y
//FRAGMENT vwum1=vwum2_ror_6
lda {m2}
asl
sta $ff
lda {m2}+1
rol
sta {m1}
lda #0
rol
sta {m1}+1
asl $ff
rol {m1}
rol {m1}+1
//FRAGMENT vbum1=_byte_vwum2
lda {m2}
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
//FRAGMENT vbum1=_inc_vbum1
inc {m1}
//FRAGMENT _stackpushbyte_=vbuc1
lda #{c1}
pha
//FRAGMENT call_vprc1
jsr {c1}
//FRAGMENT _stackpullpadding_1
pla
//FRAGMENT vbum1=vbum2_band_vbuc1
lda #{c1}
and {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_plus_1
inc {m1}
//FRAGMENT vwum1=_inc_vwum1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT pbuz1=pbuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1_gt_vbum2_then_la1
lda {m2}
cmp {m1}
bcc {la1}
//FRAGMENT vdum1=_dword_vwum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
//FRAGMENT vwum1_neq_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bne {la1}
lda {m1}
cmp #<{c1}
bne {la1}
//FRAGMENT pbuz1=pbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT _deref_pwuz1=vwum2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT vwum1_neq_vbuc1_then_la1
lda {m1}+1
bne {la1}
lda {m1}
cmp #{c1}
bne {la1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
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
//FRAGMENT _deref_pbuc1=vbuc2
lda #{c2}
sta {c1}
//FRAGMENT vwum1=vbum2_word_vbuc1
lda #{c1}
ldy {m2}
sty {m1}+1
sta {m1}
//FRAGMENT _deref_pwuc1=vwum1
lda {m1}
sta {c1}
lda {m1}+1
sta {c1}+1
//FRAGMENT vbum1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
sta {m1}
//FRAGMENT vbum1=vbum2_ror_4
lda {m2}
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vbum1=vbum2_rol_1
lda {m2}
asl
sta {m1}
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1}
lda {c2}+1,y
sta {c1}+1
//FRAGMENT vbum1=vbum2_ror_6
lda {m2}
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbum1=vbum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_vbum3
lda {m2}
ora {m3}
sta {m1}
//FRAGMENT vbum1=vbum2_rol_4
lda {m2}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vwum1=vbum2_word_vbum3
lda {m2}
sta {m1}+1
lda {m3}
sta {m1}
//FRAGMENT vbum1_le__deref_pbuc1_then_la1
lda {c1}
cmp {m1}
bcs {la1}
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
//FRAGMENT pbuc1_derefidx_vbum1=vbuc2
lda #{c2}
ldy {m1}
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbum1=vbuc2
lda #{c2}
ldy {m1}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbum1=vbum2
lda {m2}
ldy {m1}
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbum1=vwum2
ldy {m1}
lda {m2}
sta {c1},y
lda {m2}+1
sta {c1}+1,y
//FRAGMENT _deref_pwuc1=vbuc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=vwum2_minus_pwuc1_derefidx_vbum3
ldy {m3}
lda {m2}
sec
sbc {c1},y
sta {m1}
lda {m2}+1
sbc {c1}+1,y
sta {m1}+1
//FRAGMENT pwuc1_derefidx_vbum1=vwuc2
ldy {m1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT vbum1=vbuz2
lda {z2}
sta {m1}
//FRAGMENT vbuz1=vbum2
lda {m2}
sta {z1}
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_minus_pwuc2_derefidx_vbum2
ldy {m2}
lda {c1},y
sec
sbc {c2},y
sta {m1}
lda {c1}+1,y
sbc {c2}+1,y
sta {m1}+1
//FRAGMENT pwuc1_derefidx_vbum1=_inc_pwuc1_derefidx_vbum1
ldx {m1}
inc {c1},x
bne !+
inc {c1}+1,x
!:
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
//FRAGMENT vdum1=vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda {m2}+2
sta {m1}+2
lda {m2}+3
sta {m1}+3
//FRAGMENT vwum1=_deref_pwuz2_band_vwuc1
ldy #0
clc
lda ({z2}),y
and #<{c1}
sta {m1}
iny
lda ({z2}),y
and #>{c1}
sta {m1}+1
//FRAGMENT vwum1_eq_vwuc1_then_la1
lda {m1}
cmp #<{c1}
bne !+
lda {m1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_plus_vwum2
ldy {m1}
lda {c1},y
clc
adc {m2}
sta {c1},y
lda {c1}+1,y
adc {m2}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_minus_vwum2
ldy {m1}
lda {c1},y
sec
sbc {m2}
sta {c1},y
lda {c1}+1,y
sbc {m2}+1
sta {c1}+1,y
//FRAGMENT pbuz1=_inc_pbuz1
inc {z1}
bne !+
inc {z1}+1
!:
//FRAGMENT _stackpushbyte_=vbum1
lda {m1}
pha
//FRAGMENT _deref_pbuc1_lt__deref_pbuc2_then_la1
lda {c1}
cmp {c2}
bcc {la1}
//FRAGMENT 0_neq_pbuc1_derefidx_(_deref_pbuc2)_then_la1
ldy {c2}
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT vbum1=_deref_pbuc1_minus_1
ldx {c1}
dex
stx {m1}
//FRAGMENT vbum1=vbum2_rol_5
lda {m2}
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vwum1=vwum2_bor_vwum3
lda {m2}
ora {m3}
sta {m1}
lda {m2}+1
ora {m3}+1
sta {m1}+1
//FRAGMENT _deref_pwuc1=_inc__deref_pwuc1
inc {c1}
bne !+
inc {c1}+1
!:
//FRAGMENT _deref_pwuz1=_deref_pwuz2_bor_vwuc1
ldy #0
lda ({z2}),y
ora #<{c1}
sta ({z1}),y
iny
lda ({z2}),y
ora #>{c1}
sta ({z1}),y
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
//FRAGMENT pwuc1_derefidx_vbum1=_dec_pwuc1_derefidx_vbum1
ldx {m1}
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
//FRAGMENT 0_eq_vwum1_then_la1
lda {m1}
ora {m1}+1
beq {la1}
//FRAGMENT vwum1=vwum2_plus_vwum3
lda {m2}
clc
adc {m3}
sta {m1}
lda {m2}+1
adc {m3}+1
sta {m1}+1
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
//FRAGMENT vwum1=vwum2_plus_1
clc
lda {m2}
adc #1
sta {m1}
lda {m2}+1
adc #0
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
//FRAGMENT vwum1_gt_vwum2_then_la1
lda {m2}+1
cmp {m1}+1
bcc {la1}
bne !+
lda {m2}
cmp {m1}
bcc {la1}
!:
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
//FRAGMENT vbum1_lt_vbuc1_then_la1
lda {m1}
cmp #{c1}
bcc {la1}
//FRAGMENT vbum1=_byte_vdum2
lda {m2}
sta {m1}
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
//FRAGMENT _deref_pbuz1=vbuc1
lda #{c1}
ldy #0
sta ({z1}),y
//FRAGMENT vbum1=vbum2_rol_2
lda {m2}
asl
asl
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
//FRAGMENT pbuz1=pbuz2
lda {z2}
sta {z1}
lda {z2}+1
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
//FRAGMENT vbsm1=vbsc1
lda #{c1}
sta {m1}
//FRAGMENT 0_neq_vbsm1_then_la1
lda {m1}
cmp #0
bne {la1}
//FRAGMENT pwuz1=pwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbum1_lt_vbum2_then_la1
lda {m1}
cmp {m2}
bcc {la1}
//FRAGMENT vwum1=pwuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vbum1=_byte2_vdum2
lda {m2}+2
sta {m1}
//FRAGMENT vwum1=_word0_vdum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
//FRAGMENT vwum1_eq_vwum2_then_la1
lda {m1}
cmp {m2}
bne !+
lda {m1}+1
cmp {m2}+1
beq {la1}
!:
//FRAGMENT vwum1=vwum2_minus_vwum3
lda {m2}
sec
sbc {m3}
sta {m1}
lda {m2}+1
sbc {m3}+1
sta {m1}+1
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbuc2
lda #{c2}
ora {c1}
sta {c1}
//FRAGMENT _deref_pbuc1=_deref_pbuc2
lda {c2}
sta {c1}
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
//FRAGMENT 0_neq__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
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
//FRAGMENT _deref_pwuz1=_deref_pwuz2_band_vwuc1
ldy #0
lda ({z2}),y
and #<{c1}
sta ({z1}),y
iny
lda ({z2}),y
and #>{c1}
sta ({z1}),y
//FRAGMENT vdum1=vwum2_rol_3
lda {m2}
asl
sta {m1}
lda {m2}+1
rol
sta {m1}+1
lda #0
sta {m1}+3
rol
sta {m1}+2
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
//FRAGMENT vwum1=vwum1_band_vwuc1
lda {m1}
and #<{c1}
sta {m1}
lda {m1}+1
and #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum1_rol_1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum1_ror_3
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
//FRAGMENT vbum1=vbum2_bor_vbum1
lda {m1}
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbum1_rol_4
lda {m1}
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=vbum1_rol_5
lda {m1}
asl
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbsm1=vbsm2_minus_vbsm1
lda {m2}
sec
sbc {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_rol_1
asl {m1}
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
//FRAGMENT vbum1=vbum1_bor_vbum2
lda {m1}
ora {m2}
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
//FRAGMENT vwum1=vwum1_minus_pwuc1_derefidx_vbum2
ldy {m2}
lda {m1}
sec
sbc {c1},y
sta {m1}
lda {m1}+1
sbc {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=vwum1_bor_vwum2
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vwum1=_deref_pwuc1_plus_vwum1
clc
lda {m1}
adc {c1}
sta {m1}
lda {m1}+1
adc {c1}+1
sta {m1}+1
//FRAGMENT vwum1=vwum2_bor_vwum1
lda {m1}
ora {m2}
sta {m1}
lda {m1}+1
ora {m2}+1
sta {m1}+1
//FRAGMENT vwum1=vwum1_plus_vbum2
lda {m2}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vbum1=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_1
inc {m1}
bne !+
inc {m1}+1
!:
//FRAGMENT vdum1=vdum1_rol_3
ldy #3
!:
asl {m1}
rol {m1}+1
rol {m1}+2
rol {m1}+3
dey
bne !-
//FRAGMENT vwum1_eq_0_then_la1
lda {m1}
ora {m1}+1
beq {la1}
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
//FRAGMENT vdum1=vduc1
lda #<{c1}
sta {m1}
lda #>{c1}
sta {m1}+1
lda #<{c1}>>$10
sta {m1}+2
lda #>{c1}>>$10
sta {m1}+3
//FRAGMENT vdum1_lt_vduc1_then_la1
lda {m1}+3
cmp #>{c1}>>$10
bcc {la1}
bne !+
lda {m1}+2
cmp #<{c1}>>$10
bcc {la1}
bne !+
lda {m1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {m1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT 0_eq__deref_pbuz1_then_la1
ldy #0
lda ({z1}),y
cmp #0
beq {la1}
//FRAGMENT vbum1_neq_vbuc1_then_la1
lda #{c1}
cmp {m1}
bne {la1}
//FRAGMENT pprz1=pprc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT _deref_pbuz1=vbum2
lda {m2}
ldy #0
sta ({z1}),y
//FRAGMENT vdum1=vdum1_plus_vwuc1
clc
lda {m1}
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
lda {m1}+2
adc #0
sta {m1}+2
lda {m1}+3
adc #0
sta {m1}+3
//FRAGMENT call__deref_pprz1
jsr {la1}
{la1}: @outside_flow
jmp ({z1})  @outside_flow
//FRAGMENT vbum1_neq_vbum2_then_la1
lda {m1}
cmp {m2}
bne {la1}
//FRAGMENT vbum1=vwum2
lda {m2}
sta {m1}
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
//FRAGMENT vwum1_lt_vwuc1_then_la1
lda {m1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {m1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vwuz1=vwuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuc1
lda {c1}
sta {z1}
//FRAGMENT vbuz1_lt__deref_pbuc1_then_la1
lda {z1}
cmp {c1}
bcc {la1}
//FRAGMENT vwuz1=vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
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
//FRAGMENT vwuz1=_deref_pwuc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus__deref_pwuc1
lda {z2}
clc
adc {c1}
sta {z1}
lda {z2}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuc1_rol_1
lda {c1}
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
//FRAGMENT vwuz1=_word__deref_pbuc1
lda {c1}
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
//FRAGMENT vbuz1=vbuz2
lda {z2}
sta {z1}
//FRAGMENT 0_eq_vbuz1_then_la1
lda {z1}
beq {la1}
//FRAGMENT vwuz1=vwuz2_band_vbuc1
lda #{c1}
and {z2}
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
//FRAGMENT pbuz1=pbuc1_plus_vwuz2
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=_deref_pbuz2
ldy #0
lda ({z2}),y
sta {z1}
//FRAGMENT vwuz1=vwuz2_band_vwuc1
lda {z2}
and #<{c1}
sta {z1}
lda {z2}+1
and #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_1
clc
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT vduz1=_dword_vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
lda #0
sta {z1}+2
sta {z1}+3
//FRAGMENT vduz1=vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
lda {z2}+2
sta {z1}+2
lda {z2}+3
sta {z1}+3
//FRAGMENT _deref_pbuz1=vbuz2
lda {z2}
ldy #0
sta ({z1}),y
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
//FRAGMENT vwuz1=vbuz2_word_vbuc1
lda #{c1}
ldy {z2}
sty {z1}+1
sta {z1}
//FRAGMENT _deref_pwuc1=vwuz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
//FRAGMENT vbuz1=_deref_pbuc1_band_vbuc2
lda #{c2}
and {c1}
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
//FRAGMENT _deref_pwuc1=pwuc2_derefidx_vbuz1
ldy {z1}
lda {c2},y
sta {c1}
lda {c2}+1,y
sta {c1}+1
//FRAGMENT vbuz1=vbuz2_ror_6
lda {z2}
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vbuz1=vbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuc1
lda #{c1}
ora {z2}
sta {z1}
//FRAGMENT vwuz1=vbuz2_word_vbuz3
lda {z2}
sta {z1}+1
lda {z3}
sta {z1}
//FRAGMENT vbuz1_le__deref_pbuc1_then_la1
lda {c1}
cmp {z1}
bcs {la1}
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
//FRAGMENT _deref_pwuc1=vwuc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT vwuz1=vwuz2_minus__deref_pwuc1
lda {z2}
sec
sbc {c1}
sta {z1}
lda {z2}+1
sbc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=_deref_pwuc1_minus__deref_pwuc2
lda {c1}
sec
sbc {c2}
sta {z1}
lda {c1}+1
sbc {c2}+1
sta {z1}+1
//FRAGMENT vbuz1_lt_vwuz2_then_la1
lda {z2}+1
bne {la1}
lda {z1}
cmp {z2}
bcc {la1}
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
//FRAGMENT _stackpushbyte_=vbuz1
lda {z1}
pha
//FRAGMENT vwuz1=vwuz2_rol_7
lda {z2}+1
lsr
lda {z2}
ror
sta {z1}+1
lda #0
ror
sta {z1}
//FRAGMENT vwuz1=vwuz1_bxor_vwuz2
lda {z1}
eor {z2}
sta {z1}
lda {z1}+1
eor {z2}+1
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
//FRAGMENT _deref_pwuc1=_deref_pwuc1_plus_vwuz1
clc
lda {c1}
adc {z1}
sta {c1}
lda {c1}+1
adc {z1}+1
sta {c1}+1
//FRAGMENT _deref_pwuc1=_deref_pwuc1_minus_vwuz1
lda {c1}
sec
sbc {z1}
sta {c1}
lda {c1}+1
sbc {z1}+1
sta {c1}+1
//FRAGMENT vbuz1=_deref_pbuc1_minus_1
ldx {c1}
dex
stx {z1}
//FRAGMENT vbuz1=vbuz2_rol_5
lda {z2}
asl
asl
asl
asl
asl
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
//FRAGMENT vwuz1=vwuz2_bor_vwuz3
lda {z2}
ora {z3}
sta {z1}
lda {z2}+1
ora {z3}+1
sta {z1}+1
//FRAGMENT vbuz1_neq_vbuc1_then_la1
lda #{c1}
cmp {z1}
bne {la1}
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
//FRAGMENT vwuz1=_deref_pwuz2_band_vwuc1
ldy #0
clc
lda ({z2}),y
and #<{c1}
sta {z1}
iny
lda ({z2}),y
and #>{c1}
sta {z1}+1
//FRAGMENT vbuz1_lt_vbuc1_then_la1
lda {z1}
cmp #{c1}
bcc {la1}
//FRAGMENT _deref_pbuz1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
ldy #0
sta ({z1}),y
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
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
//FRAGMENT vduz1=vduz2_rol_3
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
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
//FRAGMENT vwuz1=_deref_pwuz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT _deref_pwuc1=_dec__deref_pwuc1
lda {c1}
bne !+
dec {c1}+1
!:
dec {c1}
//FRAGMENT 0_eq_vwuz1_then_la1
lda {z1}
ora {z1}+1
beq {la1}
//FRAGMENT vwuz1_lt_vwuz2_then_la1
lda {z1}+1
cmp {z2}+1
bcc {la1}
bne !+
lda {z1}
cmp {z2}
bcc {la1}
!:
//FRAGMENT pduz1=pduc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vbuz1=vbuz2_minus_1
ldx {z2}
dex
stx {z1}
//FRAGMENT vbuz1_lt_vbuz2_then_la1
lda {z1}
cmp {z2}
bcc {la1}
//FRAGMENT vbuz1=_byte_vduz2
lda {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz2_rol_2
lda {z2}
asl
asl
sta {z1}
//FRAGMENT vduz1=pduz2_derefidx_vbuz3
ldy {z3}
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
//FRAGMENT vduz1_ge_vduz2_then_la1
lda {z1}+3
cmp {z2}+3
bcc !+
bne {la1}
lda {z1}+2
cmp {z2}+2
bcc !+
bne {la1}
lda {z1}+1
cmp {z2}+1
bcc !+
bne {la1}
lda {z1}
cmp {z2}
bcs {la1}
!:
//FRAGMENT vduz1=vduz2_minus_1
sec
lda {z2}
sbc #1
sta {z1}
lda {z2}+1
sbc #0
sta {z1}+1
lda {z2}+2
sbc #0
sta {z1}+2
lda {z2}+3
sbc #0
sta {z1}+3
//FRAGMENT vwuz1_ge_vwuz2_then_la1
lda {z2}+1
cmp {z1}+1
bne !+
lda {z2}
cmp {z1}
beq {la1}
!:
bcc {la1}
//FRAGMENT vwuz1=vbuz2
lda {z2}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vbuz1_neq_vbuz2_then_la1
lda {z1}
cmp {z2}
bne {la1}
//FRAGMENT vwuz1_gt_vwuz2_then_la1
lda {z2}+1
cmp {z1}+1
bcc {la1}
bne !+
lda {z2}
cmp {z1}
bcc {la1}
!:
//FRAGMENT vbuz1=vwuz2
lda {z2}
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
//FRAGMENT vwuz1_le_vwuz2_then_la1
lda {z1}+1
cmp {z2}+1
bne !+
lda {z1}
cmp {z2}
beq {la1}
!:
bcc {la1}
//FRAGMENT vbuz1=vbuz1_minus_vbuz2
lda {z1}
sec
sbc {z2}
sta {z1}
//FRAGMENT vwuz1=vbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT vduz1=vduz1_minus_vduz2
lda {z1}
sec
sbc {z2}
sta {z1}
lda {z1}+1
sbc {z2}+1
sta {z1}+1
lda {z1}+2
sbc {z2}+2
sta {z1}+2
lda {z1}+3
sbc {z2}+3
sta {z1}+3
//FRAGMENT vbuz1=_byte2_vduz2
lda {z2}+2
sta {z1}
//FRAGMENT vwuz1=_word0_vduz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vwuz1_eq_vwuz2_then_la1
lda {z1}
cmp {z2}
bne !+
lda {z1}+1
cmp {z2}+1
beq {la1}
!:
//FRAGMENT vwuz1=vwuz2_minus_vwuz3
lda {z2}
sec
sbc {z3}
sta {z1}
lda {z2}+1
sbc {z3}+1
sta {z1}+1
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
//FRAGMENT vbuz1=_byte1__deref_pwuz2
ldy #1
lda ({z2}),y
sta {z1}
//FRAGMENT vbuz1=vbuz2_ror_5
lda {z2}
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=vwuz2_rol_3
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
//FRAGMENT vduz1=vwuz2_rol_3
lda {z2}
asl
sta {z1}
lda {z2}+1
rol
sta {z1}+1
lda #0
sta {z1}+3
rol
sta {z1}+2
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
//FRAGMENT vwuz1=vwuz1_minus_vwuz2
lda {z1}
sec
sbc {z2}
sta {z1}
lda {z1}+1
sbc {z2}+1
sta {z1}+1
//FRAGMENT vbuz1=vbuz1_rol_5
lda {z1}
asl
asl
asl
asl
asl
sta {z1}
//FRAGMENT vwuz1=vwuz1_ror_3
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
lsr {z1}+1
ror {z1}
//FRAGMENT vwuz1=vwuz1_band_vwuc1
lda {z1}
and #<{c1}
sta {z1}
lda {z1}+1
and #>{c1}
sta {z1}+1
//FRAGMENT vbsz1=vbsz2_minus_vbsz1
lda {z2}
sec
sbc {z1}
sta {z1}
//FRAGMENT vwuz1=vwuz1_plus_vwuz2
clc
lda {z1}
adc {z2}
sta {z1}
lda {z1}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_plus_1
inc {z1}
bne !+
inc {z1}+1
!:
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
//FRAGMENT vbuz1=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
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
//FRAGMENT vwuz1=vwuz1_minus__deref_pwuc1
lda {z1}
sec
sbc {c1}
sta {z1}
lda {z1}+1
sbc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_rol_1
asl {z1}
rol {z1}+1
//FRAGMENT vwuz1=_deref_pwuz1_band_vwuc1
ldy #0
lda ({z1}),y
and #<{c1}
pha
iny
lda ({z1}),y
and #>{c1}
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
//FRAGMENT vduz1=vduz1_rol_3
ldy #3
!:
asl {z1}
rol {z1}+1
rol {z1}+2
rol {z1}+3
dey
bne !-
//FRAGMENT vwuz1=_deref_pwuc1_plus_vwuz1
clc
lda {z1}
adc {c1}
sta {z1}
lda {z1}+1
adc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=_deref_pwuz1
ldy #0
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vbuz1=vbuz1_ror_5
lda {z1}
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vwuz1=vwuz2_bor_vwuz1
lda {z1}
ora {z2}
sta {z1}
lda {z1}+1
ora {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_plus_vbuz2
lda {z2}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbuz1=vbuz1_rol_1
asl {z1}
//FRAGMENT vbuz1=vbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
//FRAGMENT pwuz1=pwuc1_plus_vwuz1
lda {z1}
clc
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_band_vbuc1
lda #{c1}
and {z1}
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_bor_vwuz2
lda {z1}
ora {z2}
sta {z1}
lda {z1}+1
ora {z2}+1
sta {z1}+1
//FRAGMENT vbuz1_gt_vbuz2_then_la1
lda {z2}
cmp {z1}
bcc {la1}
//FRAGMENT vduz1=vwuz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
lda #0
sta {z1}+2
sta {z1}+3
//FRAGMENT vduz1=pduc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
lda {c1}+2,y
sta {z1}+2
lda {c1}+3,y
sta {z1}+3
//FRAGMENT vwuz1=vwuz1_rol_3
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
asl {z1}
rol {z1}+1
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
//FRAGMENT isr_rom_sys_cx16_entry

//FRAGMENT _deref_pwsc1=_deref_pwsc2
lda {c2}
sta {c1}
lda {c2}+1
sta {c1}+1
//FRAGMENT _deref_pwsc1=vwsm1
lda {m1}
sta {c1}
lda {m1}+1
sta {c1}+1
//FRAGMENT 0_neq__deref_pbuc1_then_la1
lda {c1}
bne {la1}
//FRAGMENT 0_eq__deref_pbuc1_then_la1
lda {c1}
beq {la1}
//FRAGMENT vbum1=_dec_vbum1
dec {m1}
//FRAGMENT vbum1=vbum1_band_vbuc1
lda #{c1}
and {m1}
sta {m1}
//FRAGMENT vwum1=vwum1_minus_vbuc1
sec
lda {m1}
sbc #{c1}
sta {m1}
lda {m1}+1
sbc #0
sta {m1}+1
//FRAGMENT vbum1_ge_vbuc1_then_la1
lda {m1}
cmp #{c1}
bcs {la1}
//FRAGMENT vwum1=_dec_vwum1
lda {m1}
bne !+
dec {m1}+1
!:
dec {m1}
//FRAGMENT isr_rom_sys_cx16_exit
jmp $E087
//FRAGMENT 0_neq_pbuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp #0
bne {la1}
//FRAGMENT 0_eq_pbuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT vwum1=_word1_pduc1_derefidx_vbum2
ldy {m2}
lda {c1}+2,y
sta {m1}
lda {c1}+3,y
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbum1_neq_vbuc2_then_la1
lda #{c2}
ldy {m1}
cmp {c1},y
bne {la1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum1
ldy {m1}
lda {c1},y
sta {m1}
//FRAGMENT vwsm1=vwsm2_plus_vbum3
lda {m3}
clc
adc {m2}
sta {m1}
lda {m2}+1
adc #0
sta {m1}+1
//FRAGMENT vwsm1_gt_vwsm2_then_la1
lda {m2}
cmp {m1}
lda {m2}+1
sbc {m1}+1
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vwsm1_lt_vwsm2_then_la1
lda {m1}
cmp {m2}
lda {m1}+1
sbc {m2}+1
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=pbuc1_derefidx_(_deref_pbuc2)_plus_vbum1
lda {m1}
ldx {c2}
clc
adc {c1},x
ldx {c2}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbum1_neq_vbum2_then_la1
lda {m2}
ldy {m1}
cmp {c1},y
bne {la1}
//FRAGMENT pssz1=qssc1_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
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
//FRAGMENT vwsm1_lt_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT vwsm1_lt_vwsc1_then_la1
lda {m1}
cmp #<{c1}
lda {m1}+1
sbc #>{c1}
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vwsm1_gt_vwsc1_then_la1
lda #<{c1}
cmp {m1}
lda #>{c1}
sbc {m1}+1
bvc !+
eor #$80
!:
bmi {la1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT vwum1=vwum2_plus_vbuc1
lda #{c1}
clc
adc {m2}
sta {m1}
lda #0
adc {m2}+1
sta {m1}+1
//FRAGMENT vbum1=(qbuz2_derefidx_vbuc1)_derefidx_(pbuc2_derefidx_vbum3)
ldy {m3}
ldx {c2},y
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
//FRAGMENT vbum1=_byte0_vwsm2
lda {m2}
sta {m1}
//FRAGMENT vbum1=_byte1_vwsm2
lda {m2}+1
sta {m1}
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
//FRAGMENT pssz1=pssc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT _deref_qprc1=pprc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT _deref_pbuc1_ge__deref_pbuc2_then_la1
lda {c1}
cmp {c2}
bcs {la1}
//FRAGMENT _deref_pbuc1=_dec__deref_pbuc1
dec {c1}
//FRAGMENT 0_eq_pbuc1_derefidx_(_deref_pbuc2)_then_la1
ldy {c2}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pssz1=pssz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=pbuc1_derefidx_(_deref_pbuc2)_minus_vbuc3
ldx {c2}
lda {c1},x
sec
sbc #{c3}
ldx {c2}
sta {c1},x
//FRAGMENT pvoz1=pvoc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
//FRAGMENT pbuc1_derefidx_vbum1_le_0_then_la1
ldy {m1}
lda {c1},y
cmp #0
beq {la1}
//FRAGMENT pbuc1_derefidx_vbum1=_dec_pbuc1_derefidx_vbum1
ldx {m1}
dec {c1},x
//FRAGMENT pbuc1_derefidx_vbum1=pbuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1},y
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
//FRAGMENT vwsm1_le_vbsc1_then_la1
NO_SYNTHESIS
//FRAGMENT vwsm1_le_vwsc1_then_la1
lda #<{c1}
cmp {m1}
lda #>{c1}
sbc {m1}+1
bvc !+
eor #$80
!:
bpl {la1}
//FRAGMENT vwsm1=vwsm2_plus_vbsc1
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbum1_eq_vbuc2_then_la1
ldy {m1}
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT vbum1=vbuc1_plus_vbum2
lda #{c1}
clc
adc {m2}
sta {m1}
//FRAGMENT 0_eq_pwuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1},y
ora {c1}+1,y
beq {la1}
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
//FRAGMENT pbuc1_derefidx_vbum1=pbuc1_derefidx_vbum1_plus_pbsc2_derefidx_vbum1
ldx {m1}
lda {c1},x
ldy {c2},x
sty $ff
clc
adc $ff
sta {c1},x
//FRAGMENT pvoz1=qvoz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT pbuz1=pbuz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vbum1=pbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1_eq_0_then_la1
lda {m1}
beq {la1}
//FRAGMENT pbuc1_derefidx_(_deref_pbuc2)=pbuc1_derefidx_(_deref_pbuc2)_plus_vbuc3
lda #{c3}
ldx {c2}
clc
adc {c1},x
ldx {c2}
sta {c1},x
//FRAGMENT vwsm1=_deref_pwsz2
ldy #0
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwsm1=pwsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vdum1=vwum2_dword_vbuc1
lda {m2}
sta {m1}+2
lda {m2}+1
sta {m1}+3
lda #{c1}
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vbsm1=pbsz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
//FRAGMENT vwsm1=vwsm2_plus_vbsm3
lda {m3}
sta $ff
clc
adc {m2}
sta {m1}
lda $ff
ora #$7f
bmi !+
lda #0
!:
adc {m2}+1
sta {m1}+1
//FRAGMENT _deref_pwsz1=vwsm2
ldy #0
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT pwsz1_derefidx_vbuc1=vwsm2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT vbum1=vbum2_ror_2
lda {m2}
lsr
lsr
sta {m1}
//FRAGMENT vbum1=_bnot_vbum2
lda {m2}
eor #$ff
sta {m1}
//FRAGMENT vwum1_ge_vbuc1_then_la1
lda {m1}+1
bne {la1}
lda {m1}
cmp #{c1}
bcs {la1}
!:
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
//FRAGMENT pssz1=pssc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda {m2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT _deref_pbuz1_lt_vbum2_then_la1
ldy #0
lda ({z1}),y
cmp {m2}
bcc {la1}
//FRAGMENT vbum1=vbum2_plus_1
lda {m2}
inc
sta {m1}
//FRAGMENT pbuz1=pbuc1_plus_vbum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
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
//FRAGMENT pbuz1_derefidx_vbum2=vbum3
lda {m3}
ldy {m2}
sta ({z1}),y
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
//FRAGMENT vbum1=vbum2_rol_3
lda {m2}
asl
asl
asl
sta {m1}
//FRAGMENT vwum1=_word_pbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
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
//FRAGMENT vbum1=vbum2_plus_vbum3
lda {m2}
clc
adc {m3}
sta {m1}
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_rol_4
ldy #{c1}
lda ({z2}),y
asl
asl
asl
asl
sta {m1}
//FRAGMENT vbum1=_dec_vbum2
ldy {m2}
dey
sty {m1}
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
//FRAGMENT vbum1=_byte1__deref_pwuz2
ldy #1
lda ({z2}),y
sta {m1}
//FRAGMENT vbum1=vbum2_ror_5
lda {m2}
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
//FRAGMENT vbum1=vbum2_bor_vbuc1
lda #{c1}
ora {m2}
sta {m1}
//FRAGMENT _deref_qbuc1=pbuc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT pvoz1=pvoz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT pbuz1=_deref_qbuc1
lda {c1}
sta {z1}
lda {c1}+1
sta {z1}+1
//FRAGMENT pbuc1_eq__deref_qbuc2_then_la1
lda #<{c1}
cmp {c2}
bne !+
lda #>{c1}
cmp {c2}+1
beq {la1}
!:
//FRAGMENT _deref_qbuc1=pbuz1
lda {z1}
sta {c1}
lda {z1}+1
sta {c1}+1
//FRAGMENT pssz1=pssz2_plus_vbuc1
lda #{c1}
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT pbuz1_derefidx_vbuc1=vbum2
lda {m2}
ldy #{c1}
sta ({z1}),y
//FRAGMENT qbuz1_derefidx_vbuc1=pbuz2
ldy #{c1}
lda {z2}
sta ({z1}),y
iny
lda {z2}+1
sta ({z1}),y
//FRAGMENT pwuz1_derefidx_vbuc1=vwum2
ldy #{c1}
lda {m2}
sta ({z1}),y
iny
lda {m2}+1
sta ({z1}),y
//FRAGMENT pssz1_derefidx_vbuc1=_deref_pssc2_memcpy_vbuc3
ldy #{c1}
ldx #0
!:
lda {c2},x
sta ({z1}),y
iny
inx
cpx #{c3}
bne !-
//FRAGMENT pbuz1=qbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT qssc1_derefidx_vbum1=pssz2
ldy {m1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT _deref_pssc1=_deref_pssc2_memcpy_vbuc3
ldy #{c3}
!:
lda {c2}-1,y
sta {c1}-1,y
dey
bne !-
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
//FRAGMENT vbum1_gt_0_then_la1
lda {m1}
bne {la1}
//FRAGMENT vwum1=pwuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
iny
lda ({z2}),y
sta {m1}+1
//FRAGMENT vwum1=_word_pbuz2_derefidx_vbuc1
ldy #{c1}
lda ({z2}),y
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1_lt_vbum2_then_la1
lda {m1}+1
bne !+
lda {m1}
cmp {m2}
bcc {la1}
!:
//FRAGMENT vwum1=vwuz2
lda {z2}
sta {m1}
lda {z2}+1
sta {m1}+1
//FRAGMENT pbuz1=pbuz2_plus_vwum3
lda {m3}
clc
adc {z2}
sta {z1}
lda {m3}+1
adc {z2}+1
sta {z1}+1
//FRAGMENT qbuz1=qbuz2_plus_1
lda {z2}
adc #1
sta {z1}
lda {z2}+1
adc #0
sta {z1}+1
//FRAGMENT qbuz1=qbuz2_plus_vwum3
lda {z2}
clc
adc {m3}
sta {z1}
lda {z2}+1
adc {m3}+1
sta {z1}+1
//FRAGMENT pbuz1=_deref_qbuz2
ldy #0
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vwum1=vwuz2_minus_vwuc1
sec
lda {z2}
sbc #<{c1}
sta {m1}
lda {z2}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT _deref_pwuz1=vbum2
lda {m2}
ldy #0
sta ({z1}),y
tya
iny
sta ({z1}),y
//FRAGMENT vbum1_lt_pbuz2_derefidx_vbuc1_then_la1
ldy #{c1}
lda ({z2}),y

cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT qbuz1_derefidx_vbum2=pbuz3
ldy {m2}
lda {z3}
sta ({z1}),y
iny
lda {z3}+1
sta ({z1}),y
//FRAGMENT _deref_pbuc1_eq_0_then_la1
lda {c1}
beq {la1}
//FRAGMENT qssc1_derefidx_vbum1=pssc2
ldy {m1}
lda #<{c2}
sta {c1},y
lda #>{c2}
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbum1=_deref_pbuc2
lda {c2}
ldy {m1}
sta {c1},y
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
//FRAGMENT pbuc1_derefidx_vbum1=pbuz2_derefidx_vbuc2
ldx {m1}
ldy #{c2}
lda ({z2}),y
sta {c1},x
//FRAGMENT vbum1=pbuz2_derefidx_vbuc1_minus_1
ldy #{c1}
sec
lda ({z2}),y
sbc #1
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
//FRAGMENT _deref_pbuc1_ge_vbuc2_then_la1
lda {c1}
cmp #{c2}
bcs {la1}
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
//FRAGMENT vwum1=vwum2_ror_2
lda {m2}+1
lsr
sta {m1}+1
lda {m2}
ror
sta {m1}
lsr {m1}+1
ror {m1}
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
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_plus_pbuz3_derefidx_vbuc2
ldy #{c2}
lda ({z3}),y
ldy {m2}
clc
adc {c1},y
sta {m1}
//FRAGMENT vwum1=vwum2_minus_vwuc1
sec
lda {m2}
sbc #<{c1}
sta {m1}
lda {m2}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT _deref_pbuz1=_dec__deref_pbuz1
ldy #0
lda ({z1}),y
sec
sbc #1
ldy #0
sta ({z1}),y
//FRAGMENT vwum1=vwum2_ror_vbuc1
ldy #{c1}
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
cpy #0
beq !e+
!:
lsr {m1}+1
ror {m1}
dey
bne !-
!e:
//FRAGMENT pbuz1_lt_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT pbuz1=pbuz2_minus_vwuc1
sec
lda {z2}
sbc #<{c1}
sta {z1}
lda {z2}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT _deref_pbuc1=_deref_pbuc1
lda {c1}
sta {c1}
//FRAGMENT _deref_qssc1=pssc2
lda #<{c2}
sta {c1}
lda #>{c2}
sta {c1}+1
//FRAGMENT pbuz1_neq_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuz1
ldy #0
lda ({z1}),y
sta {c1}
//FRAGMENT pbuz1_ge_vwum2_then_la1
lda {m2}+1
cmp {z1}+1
bne !+
lda {m2}
cmp {z1}
beq {la1}
!:
bcc {la1}
//FRAGMENT pbuz1=vbuc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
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
//FRAGMENT vbum1_ge_vbum2_then_la1
lda {m1}
cmp {m2}
bcs {la1}
//FRAGMENT _deref_pbuc1=_deref_pbuc1_bor_vbum1
lda {c1}
ora {m1}
sta {c1}
//FRAGMENT vbum1=_deref_pbuz2_rol_1
ldy #0
lda ({z2}),y
asl
sta {m1}
//FRAGMENT 0_neq_pwuc1_derefidx_vbum1_then_la1
ldy {m1}
lda {c1}+1,y
ora {c1},y
bne {la1}
//FRAGMENT _deref_pbuz1=_inc__deref_pbuz1
ldy #0
lda ({z1}),y
inc
ldy #0
sta ({z1}),y
//FRAGMENT vwum1=vwuc1_plus_vwum2
lda {m2}
clc
adc #<{c1}
sta {m1}
lda {m2}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT _deref_pbuz1_ge_vbum2_then_la1
ldy #0
lda ({z1}),y
cmp {m2}
bcs {la1}
//FRAGMENT vbum1=_deref_pbuz2_plus_1
ldy #0
lda ({z2}),y
inc
sta {m1}
//FRAGMENT pbuz1=qbuz2_derefidx_vbum3
ldy {m3}
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vdum1=vwum2
lda {m2}
sta {m1}
lda {m2}+1
sta {m1}+1
lda #0
sta {m1}+2
sta {m1}+3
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
//FRAGMENT vbum1=_deref_pbuz2_band_vbuc1
lda #{c1}
ldy #0
and ({z2}),y
sta {m1}
//FRAGMENT vbum1=_neg__deref_pbuz2
ldy #0
lda ({z2}),y
eor #$ff
clc
adc #$01
sta {m1}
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
//FRAGMENT vbum1=vbum1_bor_vbuc1
lda #{c1}
ora {m1}
sta {m1}
//FRAGMENT vbum1=vbum1_minus_vbum2
lda {m1}
sec
sbc {m2}
sta {m1}
//FRAGMENT pbuc1_eq_pbuz1_then_la1
lda {z1}
cmp #<{c1}
bne !+
lda {z1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT pbuc1_neq_pbuz1_then_la1
lda {z1}+1
cmp #>{c1}
bne {la1}
lda {z1}
cmp #<{c1}
bne {la1}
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
//FRAGMENT vwum1_le_vwum2_then_la1
lda {m1}+1
cmp {m2}+1
bne !+
lda {m1}
cmp {m2}
beq {la1}
!:
bcc {la1}
//FRAGMENT pwuz1_derefidx_vbuc1=pwuz1_derefidx_vbuc2
ldy #{c2}
lda ({z1}),y
ldy #{c1}
sta ({z1}),y
ldy #{c2}+1
lda ({z1}),y
ldy #{c1}+1
sta ({z1}),y
//FRAGMENT pbuc1_derefidx_(pbuc2_derefidx_vbum1)=vbuc3
lda #{c3}
ldy {m1}
ldx {c2},y
sta {c1},x
//FRAGMENT pssz1=pssc1_plus_vbum2
lda {m2}
clc
adc #<{c1}
sta {z1}
lda #>{c1}
adc #0
sta {z1}+1
//FRAGMENT pbuz1_lt_pbuz2_then_la1
lda {z1}+1
cmp {z2}+1
bcc {la1}
bne !+
lda {z1}
cmp {z2}
bcc {la1}
!:
//FRAGMENT vbum1=vbum1_ror_2
lda {m1}
lsr
lsr
sta {m1}
//FRAGMENT pbuz1=pbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT pbuz1=pbuz1_plus_vwum2
clc
lda {z1}
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
//FRAGMENT vwum1=vwum1_minus_vwuc1
lda {m1}
sec
sbc #<{c1}
sta {m1}
lda {m1}+1
sbc #>{c1}
sta {m1}+1
//FRAGMENT vwum1=vwum1_ror_vbuc1
ldy #{c1}
!:
lsr {m1}+1
ror {m1}
dey
bne !-
!e:
//FRAGMENT pbuz1=qbuz1_derefidx_vbuc1
ldy #{c1}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
//FRAGMENT vbum1=vbum1_plus_vbum2
lda {m1}
clc
adc {m2}
sta {m1}
//FRAGMENT vwum1=vwum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vwsm1=vwsm1_plus_vbum2
lda {m1}
clc
adc {m2}
sta {m1}
lda {m1}+1
adc #0
sta {m1}+1
//FRAGMENT vwsm1=vwsm1_ror_2
lda {m1}+1
cmp #$80
ror {m1}+1
ror {m1}
lda {m1}+1
cmp #$80
ror {m1}+1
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
//FRAGMENT vwsm1=vwsm1_plus_vbsc1
lda {m1}
clc
adc #<{c1}
sta {m1}
lda {m1}+1
adc #>{c1}
sta {m1}+1
//FRAGMENT vdum1=vdum1_rol_8
lda {m1}+2
sta {m1}+3
lda {m1}+1
sta {m1}+2
lda {m1}
sta {m1}+1
lda #0
sta {m1}
//FRAGMENT vbum1=vbum1_rol_2
lda {m1}
asl
asl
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
//FRAGMENT vbum1=pbuz2_derefidx_vbum1
ldy {m1}
lda ({z2}),y
sta {m1}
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
//FRAGMENT qbuz1=qbuz1_plus_1
lda {z1}
adc #1
sta {z1}
lda {z1}+1
adc #0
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
//FRAGMENT vwum1=vwum1_rol_4
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT vwum1=vwum1_rol_3
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
asl {m1}
rol {m1}+1
//FRAGMENT pbuz1=pbuz1_minus_vwuc1
lda {z1}
sec
sbc #<{c1}
sta {z1}
lda {z1}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT vbum1=vbum1_ror_5
lda {m1}
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT qbuz1=qbuz1_plus_vwum2
lda {z1}
clc
adc {m2}
sta {z1}
lda {z1}+1
adc {m2}+1
sta {z1}+1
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
//FRAGMENT pbuz1=qbuz1_derefidx_vbum2
ldy {m2}
lda ({z1}),y
pha
iny
lda ({z1}),y
sta {z1}+1
pla
sta {z1}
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
//FRAGMENT _deref_pwuc1=_deref_pwuc1_minus_vwuc2
lda {c1}
sec
sbc #<{c2}
sta {c1}
lda {c1}+1
sbc #>{c2}
sta {c1}+1
//FRAGMENT _deref_pwuc1=_deref_pwuc1_plus_vwuc2
lda {c1}
clc
adc #<{c2}
sta {c1}
lda {c1}+1
adc #>{c2}
sta {c1}+1
//FRAGMENT vwuz1_lt_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vwuc1_gt_vwuz1_then_la1
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vwuz1_ge_vwuc1_then_la1
lda {z1}+1
cmp #>{c1}
bcc !+
bne {la1}
lda {z1}
cmp #<{c1}
bcs {la1}
!:
//FRAGMENT vwuz1_eq_vwuc1_then_la1
lda {z1}
cmp #<{c1}
bne !+
lda {z1}+1
cmp #>{c1}
beq {la1}
!:
//FRAGMENT vwuz1=vwuz2_minus_vwuc1
sec
lda {z2}
sbc #<{c1}
sta {z1}
lda {z2}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_vwuc1
lda {z2}
clc
adc #<{c1}
sta {z1}
lda {z2}+1
adc #>{c1}
sta {z1}+1
//FRAGMENT vwuz1=vwuz1_minus_vwuc1
lda {z1}
sec
sbc #<{c1}
sta {z1}
lda {z1}+1
sbc #>{c1}
sta {z1}+1
//FRAGMENT pwuc1_derefidx_vbuz1=vwuz2
ldy {z1}
lda {z2}
sta {c1},y
lda {z2}+1
sta {c1}+1,y
//FRAGMENT vwuz1=pwuc1_derefidx_vbuz2_band_vwuc2
ldy {z2}
lda {c1},y
and #<{c2}
sta {z1}
lda {c1}+1,y
and #>{c2}
sta {z1}+1
//FRAGMENT pwuc1_derefidx_vbuz1=pwuc1_derefidx_vbuz1_bor_vwuc2
ldy {z1}
lda {c1},y
ora #<{c2}
sta {c1},y
lda {c1}+1,y
ora #>{c2}
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuz2
lda {z2}
ldy {z1}
sta {c1},y
//FRAGMENT vwuz1=pwuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
//FRAGMENT pwuc1_derefidx_vbuz1=pwuc1_derefidx_vbuz1_band_vwuc2
ldy {z1}
lda {c1},y
and #<{c2}
sta {c1},y
lda {c1}+1,y
and #>{c2}
sta {c1}+1,y
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz1
ldy {z1}
lda {c1},y
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=vbuc2
lda #{c2}
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuz1
ldy {z1}
tya
sta {c1},y
//FRAGMENT vbuz1=_byte1_pwuc1_derefidx_vbuz2
ldy {z2}
lda {c1}+1,y
sta {z1}
//FRAGMENT vbuz1=_byte1_pwuc1_derefidx_vbuz1
ldy {z1}
lda {c1}+1,y
sta {z1}
//FRAGMENT vwum1=pwuc1_derefidx_vbum2_band_vwuc2
ldy {m2}
lda {c1},y
and #<{c2}
sta {m1}
lda {c1}+1,y
and #>{c2}
sta {m1}+1
//FRAGMENT pbuc1_derefidx_vbum1=vbum1
ldy {m1}
tya
sta {c1},y
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_bor_vwuc2
ldy {m1}
lda {c1},y
ora #<{c2}
sta {c1},y
lda {c1}+1,y
ora #>{c2}
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_band_vwuc2
ldy {m1}
lda {c1},y
and #<{c2}
sta {c1},y
lda {c1}+1,y
and #>{c2}
sta {c1}+1,y
//FRAGMENT vbuaa=_deref_pbuc1
lda {c1}
//FRAGMENT vbuxx=_deref_pbuc1
ldx {c1}
//FRAGMENT vbuaa_lt__deref_pbuc1_then_la1
cmp {c1}
bcc {la1}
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
//FRAGMENT vbum1=vbuaa
sta {m1}
//FRAGMENT vbuaa=vbum1
lda {m1}
//FRAGMENT vbuxx=vbum1
ldx {m1}
//FRAGMENT 0_eq_vbuaa_then_la1
cmp #0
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
//FRAGMENT vbum1=vbuxx
stx {m1}
//FRAGMENT vbuaa=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
//FRAGMENT vbuxx=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
tax
//FRAGMENT vbuyy=vbum1_plus_vbuc1
lda #{c1}
clc
adc {m1}
tay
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
//FRAGMENT vbuaa=_byte_vwum1
lda {m1}
//FRAGMENT vbuxx=_byte_vwum1
ldx {m1}
//FRAGMENT vbuaa_gt_vbum1_then_la1
cmp {m1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuaa_neq_vbuc1_then_la1
cmp #{c1}
bne {la1}
//FRAGMENT _deref_pbuz1=vbuaa
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=vbuxx
txa
ldy #0
sta ({z1}),y
//FRAGMENT _deref_pbuz1=vbuyy
tya
ldy #0
sta ({z1}),y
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
//FRAGMENT vwum1=vbuaa_word_vbuc1
ldy #{c1}
sta {m1}+1
sty {m1}
//FRAGMENT vwum1=vbuxx_word_vbuc1
lda #{c1}
stx {m1}+1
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
//FRAGMENT vbuaa=vbum1_rol_1
lda {m1}
asl
//FRAGMENT vbuaa=vbuaa_rol_1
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
//FRAGMENT vbuyy=vbum1_rol_1
lda {m1}
asl
tay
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
//FRAGMENT vbum1=vbuaa_ror_6
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbum1=vbuxx_ror_6
txa
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbum1=vbuyy_ror_6
tya
rol
rol
rol
and #$03
sta {m1}
//FRAGMENT vbuaa=vbum1_ror_6
lda {m1}
rol
rol
rol
and #$03
//FRAGMENT vbuaa=vbuaa_ror_6
rol
rol
rol
and #$03
//FRAGMENT vbuaa=vbuxx_ror_6
txa
rol
rol
rol
and #$03
//FRAGMENT vbuaa=vbuyy_ror_6
tya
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
//FRAGMENT vbuxx=vbuaa_ror_6
rol
rol
rol
and #$03
tax
//FRAGMENT vbuxx=vbuxx_ror_6
txa
rol
rol
rol
and #$03
tax
//FRAGMENT vbuxx=vbuyy_ror_6
tya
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
//FRAGMENT vbuyy=vbuaa_ror_6
rol
rol
rol
and #$03
tay
//FRAGMENT vbuyy=vbuxx_ror_6
txa
rol
rol
rol
and #$03
tay
//FRAGMENT vbuyy=vbuyy_ror_6
tya
rol
rol
rol
and #$03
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
//FRAGMENT vbuaa=vbuaa_plus_vbuc1
clc
adc #{c1}
//FRAGMENT vbuaa=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
//FRAGMENT vbuaa=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
//FRAGMENT vbuxx=vbuaa_plus_vbuc1
clc
adc #{c1}
tax
//FRAGMENT vbuxx=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
tax
//FRAGMENT vbuxx=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
tax
//FRAGMENT vbuyy=vbuaa_plus_vbuc1
clc
adc #{c1}
tay
//FRAGMENT vbuyy=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
tay
//FRAGMENT vbuyy=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
tay
//FRAGMENT vbum1=vbum2_bor_vbuxx
txa
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbum2_bor_vbuyy
tya
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuaa_bor_vbum2
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuaa_bor_vbuxx
stx $ff
ora $ff
sta {m1}
//FRAGMENT vbum1=vbuaa_bor_vbuyy
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbum1=vbuxx_bor_vbum2
txa
ora {m2}
sta {m1}
//FRAGMENT vbum1=vbuxx_bor_vbuxx
stx {m1}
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
//FRAGMENT vbuaa_le__deref_pbuc1_then_la1
ldy {c1}
sta $ff
cpy $ff
bcs {la1}
//FRAGMENT vbuxx_lt__deref_pbuc1_then_la1
cpx {c1}
bcc {la1}
//FRAGMENT vwum1=_word_vbuaa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_vbuxx
txa
sta {m1}
lda #0
sta {m1}+1
//FRAGMENT vwum1=_word_vbuyy
tya
sta {m1}
lda #0
sta {m1}+1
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
//FRAGMENT pbuc1_derefidx_vbuxx=vbum1
lda {m1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbum1
lda {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbum1=vbuxx
ldy {m1}
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbuxx
txa
sta {c1},x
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
//FRAGMENT vbuaa=vbuz1
lda {z1}
//FRAGMENT vbuxx=vbuz1
ldx {z1}
//FRAGMENT vbuz1=vbuaa
sta {z1}
//FRAGMENT vbum1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx
lda {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy
lda {c1},y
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
//FRAGMENT vbuaa_lt_vwum1_then_la1
ldy {m1}+1
bne {la1}
cmp {m1}
bcc {la1}
//FRAGMENT vbuaa_lt_vbuc1_then_la1
cmp #{c1}
bcc {la1}
//FRAGMENT vwum1=pwuc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
lda {c1}+1,y
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuaa_band_vwuc2
tay
lda {c1},y
and #<{c2}
sta {m1}
lda {c1}+1,y
and #>{c2}
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuxx_band_vwuc2
lda {c1},x
and #<{c2}
sta {m1}
lda {c1}+1,x
and #>{c2}
sta {m1}+1
//FRAGMENT vwum1=pwuc1_derefidx_vbuyy_band_vwuc2
lda {c1},y
and #<{c2}
sta {m1}
lda {c1}+1,y
and #>{c2}
sta {m1}+1
//FRAGMENT vbuaa_eq_vbuc1_then_la1
cmp #{c1}
beq {la1}
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_plus_vwum1
tay
lda {c1},y
clc
adc {m1}
sta {c1},y
lda {c1}+1,y
adc {m1}+1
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
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_minus_vwum1
tay
lda {c1},y
sec
sbc {m1}
sta {c1},y
lda {c1}+1,y
sbc {m1}+1
sta {c1}+1,y
//FRAGMENT _stackpushbyte_=vbuaa
pha
//FRAGMENT vbuaa=_deref_pbuc1_minus_1
lda {c1}
sec
sbc #1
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
//FRAGMENT vbum1=pbuc1_derefidx_vbuaa
tay
lda {c1},y
sta {m1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuaa
tay
lda {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuaa
tax
sta {c1},x
//FRAGMENT vbuxx=pbuc1_derefidx_vbuaa
tay
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_vbuaa
tax
ldy {c1},x
//FRAGMENT pbuc1_derefidx_vbum1=vbuaa
ldy {m1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbum1
tay
lda {m1}
sta {c1},y
//FRAGMENT vbuxx_lt_vbuc1_then_la1
cpx #{c1}
bcc {la1}
//FRAGMENT pwuc1_derefidx_vbuaa=vwum1
tay
lda {m1}
sta {c1},y
lda {m1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_bor_vwuc2
tay
lda {c1},y
ora #<{c2}
sta {c1},y
lda {c1}+1,y
ora #>{c2}
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_bor_vwuc2
lda {c1},x
ora #<{c2}
sta {c1},x
lda {c1}+1,x
ora #>{c2}
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_bor_vwuc2
lda {c1},y
ora #<{c2}
sta {c1},y
lda {c1}+1,y
ora #>{c2}
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuaa=_dec_pwuc1_derefidx_vbuaa
tax
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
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
//FRAGMENT pwuc1_derefidx_vbuaa=_inc_pwuc1_derefidx_vbuaa
tax
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT vbuxx_neq_vbuc1_then_la1
cpx #{c1}
bne {la1}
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
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx
lda {c1},x
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy
lda {c1},y
tay
//FRAGMENT vbum1_neq_vbuxx_then_la1
cpx {m1}
bne {la1}
//FRAGMENT vbuxx=vwum1
ldx {m1}
//FRAGMENT vbuaa=_byte_vdum1
lda {m1}
//FRAGMENT vbuxx=_byte_vdum1
lda {m1}
tax
//FRAGMENT vbuyy=_byte_vdum1
lda {m1}
tay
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
//FRAGMENT vbum1=vbuaa_rol_2
asl
asl
sta {m1}
//FRAGMENT vbum1=vbuxx_rol_2
txa
asl
asl
sta {m1}
//FRAGMENT vbum1=vbuyy_rol_2
tya
asl
asl
sta {m1}
//FRAGMENT vbuaa=vbum1_rol_2
lda {m1}
asl
asl
//FRAGMENT vbuaa=vbuaa_rol_2
asl
asl
//FRAGMENT vbuaa=vbuxx_rol_2
txa
asl
asl
//FRAGMENT vbuaa=vbuyy_rol_2
tya
asl
asl
//FRAGMENT vbuxx=vbum1_rol_2
lda {m1}
asl
asl
tax
//FRAGMENT vbuxx=vbuaa_rol_2
asl
asl
tax
//FRAGMENT vbuxx=vbuxx_rol_2
txa
asl
asl
tax
//FRAGMENT vbuxx=vbuyy_rol_2
tya
asl
asl
tax
//FRAGMENT vbuyy=vbum1_rol_2
lda {m1}
asl
asl
tay
//FRAGMENT vbuyy=vbuaa_rol_2
asl
asl
tay
//FRAGMENT vbuyy=vbuxx_rol_2
txa
asl
asl
tay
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
//FRAGMENT 0_neq_vbuxx_then_la1
cpx #0
bne {la1}
//FRAGMENT vbsaa=_sbyte_vwum1
lda {m1}
//FRAGMENT vbsxx=_sbyte_vwum1
ldx {m1}
//FRAGMENT 0_eq_vbuxx_then_la1
cpx #0
beq {la1}
//FRAGMENT vbsm1=vbsc1_minus_vbsaa
eor #$ff
sec
adc #{c1}
sta {m1}
//FRAGMENT vbsm1=vbsc1_minus_vbsxx
txa
eor #$ff
sec
adc #{c1}
sta {m1}
//FRAGMENT vbsm1=vbsc1_minus_vbsyy
tya
eor #$ff
sec
adc #{c1}
sta {m1}
//FRAGMENT _stackpushbyte_=vbuxx
txa
pha
//FRAGMENT _stackpushbyte_=vbuyy
tya
pha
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
//FRAGMENT vbuaa=_byte0_pbuz1
lda {z1}
//FRAGMENT vbuxx=_byte0_pbuz1
ldx {z1}
//FRAGMENT vbuaa=_byte1_pbuz1
lda {z1}+1
//FRAGMENT vbuxx=_byte1_pbuz1
ldx {z1}+1
//FRAGMENT vbum1_neq_vbuaa_then_la1
cmp {m1}
bne {la1}
//FRAGMENT vbuxx_neq_vbum1_then_la1
cpx {m1}
bne {la1}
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
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_band_vwuc2
tay
lda {c1},y
and #<{c2}
sta {c1},y
lda {c1}+1,y
and #>{c2}
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_band_vwuc2
lda {c1},x
and #<{c2}
sta {c1},x
lda {c1}+1,x
and #>{c2}
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_band_vwuc2
lda {c1},y
and #<{c2}
sta {c1},y
lda {c1}+1,y
and #>{c2}
sta {c1}+1,y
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
//FRAGMENT vbuyy=_byte0_vwum1
ldy {m1}
//FRAGMENT _deref_pbuc1=vbuyy
sty {c1}
//FRAGMENT vbuyy=_byte1_vwum1
ldy {m1}+1
//FRAGMENT vbuyy=_deref_pbuc1
ldy {c1}
//FRAGMENT vbuyy=_byte0_pbuz1
ldy {z1}
//FRAGMENT vbuyy=_byte1_pbuz1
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
//FRAGMENT vbuyy=vbuc1
ldy #{c1}
//FRAGMENT vbuyy_lt__deref_pbuc1_then_la1
cpy {c1}
bcc {la1}
//FRAGMENT vbuaa=vbuc1
lda #{c1}
//FRAGMENT vbuxx_le__deref_pbuc1_then_la1
lda {c1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuxx=_deref_pbuc1_minus_1
ldx {c1}
dex
//FRAGMENT vbuyy=vbum1
ldy {m1}
//FRAGMENT vbuyy_le__deref_pbuc1_then_la1
lda {c1}
sty $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuyy=_deref_pbuc1_minus_1
lda {c1}
tay
dey
//FRAGMENT vbuyy=_inc_vbuyy
iny
//FRAGMENT vbuaa_neq_vbum1_then_la1
cmp {m1}
bne {la1}
//FRAGMENT vbum1=vbuyy
sty {m1}
//FRAGMENT vbuyy_neq_vbuc1_then_la1
cpy #{c1}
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
//FRAGMENT pbuc1_derefidx_vbuaa=vbuxx
tay
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuyy=vbuaa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuyy
tax
tya
sta {c1},x
//FRAGMENT vbuyy_lt_vbuc1_then_la1
cpy #{c1}
bcc {la1}
//FRAGMENT vbuaa=vbuxx
txa
//FRAGMENT vbuaa=vbuyy
tya
//FRAGMENT vbuxx=vbuaa
tax
//FRAGMENT vbuxx=vbuyy
tya
tax
//FRAGMENT vbuyy=vbuaa
tay
//FRAGMENT vbuyy=vbuxx
txa
tay
//FRAGMENT pwuc1_derefidx_vbuyy=_inc_pwuc1_derefidx_vbuyy
tya
tax
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT 0_neq_vbuyy_then_la1
cpy #0
bne {la1}
//FRAGMENT vbuyy=_byte2_vdum1
ldy {m1}+2
//FRAGMENT vwum1=vbuyy_word_vbuc1
lda #{c1}
sty {m1}+1
sta {m1}
//FRAGMENT vbuyy=vwum1
ldy {m1}
//FRAGMENT vbsaa=_inc_vbsaa
inc
//FRAGMENT vbsxx=_inc_vbsxx
inx
//FRAGMENT vbsyy=_sbyte_vwum1
ldy {m1}
//FRAGMENT vbsyy=_inc_vbsyy
iny
//FRAGMENT vbuxx_gt_vbum1_then_la1
cpx {m1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuyy=_byte_vwum1
ldy {m1}
//FRAGMENT vbuyy_gt_vbum1_then_la1
cpy {m1}
beq !+
bcs {la1}
!:
//FRAGMENT 0_eq_vbuyy_then_la1
cpy #0
beq {la1}
//FRAGMENT vbum1_gt_vbuxx_then_la1
cpx {m1}
bcc {la1}
//FRAGMENT vbuaa_gt_vbuxx_then_la1
sta $ff
cpx $ff
bcc {la1}
//FRAGMENT vbuyy_gt_vbuxx_then_la1
sty $ff
cpx $ff
bcc {la1}
//FRAGMENT vbum1_gt_vbuyy_then_la1
cpy {m1}
bcc {la1}
//FRAGMENT vbuaa_gt_vbuyy_then_la1
sta $ff
cpy $ff
bcc {la1}
//FRAGMENT vbuxx_gt_vbuyy_then_la1
stx $ff
cpy $ff
bcc {la1}
//FRAGMENT vbuz1=vbuyy
sty {z1}
//FRAGMENT vbuyy_eq_vbuc1_then_la1
cpy #{c1}
beq {la1}
//FRAGMENT vbuaa=vbuaa_bor_vbum1
ora {m1}
//FRAGMENT vbuxx=vbuaa_bor_vbum1
ora {m1}
tax
//FRAGMENT vbuyy=vbuaa_bor_vbum1
ora {m1}
tay
//FRAGMENT vbum1=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbuaa_bor_vbuxx
stx $ff
ora $ff
//FRAGMENT vbuaa=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
//FRAGMENT vbuxx=vbuaa_bor_vbuxx
stx $ff
ora $ff
tax
//FRAGMENT vbuxx=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
tax
//FRAGMENT vbuyy=vbuaa_bor_vbuxx
stx $ff
ora $ff
tay
//FRAGMENT vbuyy=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
tay
//FRAGMENT vbum1=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
sta {m1}
//FRAGMENT vbuaa=vbum1_bor_vbuyy
tya
ora {m1}
//FRAGMENT vbuaa=vbuaa_bor_vbuyy
sty $ff
ora $ff
//FRAGMENT vbuaa=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
//FRAGMENT vbuxx=vbum1_bor_vbuyy
tya
ora {m1}
tax
//FRAGMENT vbuxx=vbuaa_bor_vbuyy
sty $ff
ora $ff
tax
//FRAGMENT vbuxx=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
tax
//FRAGMENT vbuyy=vbum1_bor_vbuyy
tya
ora {m1}
tay
//FRAGMENT vbuyy=vbuaa_bor_vbuyy
sty $ff
ora $ff
tay
//FRAGMENT vbuyy=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
tay
//FRAGMENT vwum1=vwum1_plus_vbuaa
clc
adc {m1}
sta {m1}
bcc !+
inc {m1}+1
!:
//FRAGMENT vbuaa=_byte1_vwuz1
lda {z1}+1
//FRAGMENT vbuxx=_byte1_vwuz1
ldx {z1}+1
//FRAGMENT vbuaa=_byte0_vwuz1
lda {z1}
//FRAGMENT vbuxx=_byte0_vwuz1
ldx {z1}
//FRAGMENT vwuz1=vwuz2_plus_vbuaa
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_vbuxx
txa
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_plus_vbuyy
tya
clc
adc {z2}
sta {z1}
lda #0
adc {z2}+1
sta {z1}+1
//FRAGMENT vbuaa=_byte_vwuz1
lda {z1}
//FRAGMENT vbuxx=_byte_vwuz1
ldx {z1}
//FRAGMENT vbuaa_gt_vbuz1_then_la1
cmp {z1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuz1=vbuc1_rol_vbuaa
tay
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=vbuc1_rol_vbuxx
lda #{c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=vbuc1_rol_vbuyy
lda #{c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuaa=vbuc1_rol_vbuz1
lda #{c1}
ldy {z1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuc1_rol_vbuz1
lda #{c1}
ldx {z1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuc1_rol_vbuz1
lda #{c1}
ldy {z1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vwuz1=vbuaa_word_vbuc1
ldy #{c1}
sta {z1}+1
sty {z1}
//FRAGMENT vwuz1=vbuxx_word_vbuc1
lda #{c1}
stx {z1}+1
sta {z1}
//FRAGMENT vbuaa=vbuz1_ror_4
lda {z1}
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuz1_ror_4
lda {z1}
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuz1_ror_4
lda {z1}
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuz1=vbuaa_ror_4
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuxx_ror_4
txa
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuyy_ror_4
tya
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuaa_rol_1
asl
sta {z1}
//FRAGMENT vbuz1=vbuxx_rol_1
txa
asl
sta {z1}
//FRAGMENT vbuz1=vbuyy_rol_1
tya
asl
sta {z1}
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
//FRAGMENT vbuz1=vbuaa_ror_6
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vbuz1=vbuxx_ror_6
txa
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vbuz1=vbuyy_ror_6
tya
rol
rol
rol
and #$03
sta {z1}
//FRAGMENT vbuaa=vbuz1_ror_6
lda {z1}
rol
rol
rol
and #$03
//FRAGMENT vbuxx=vbuz1_ror_6
lda {z1}
rol
rol
rol
and #$03
tax
//FRAGMENT vbuyy=vbuz1_ror_6
lda {z1}
rol
rol
rol
and #$03
tay
//FRAGMENT vbuz1=vbuaa_plus_vbuc1
clc
adc #{c1}
sta {z1}
//FRAGMENT vbuz1=vbuxx_plus_vbuc1
txa
clc
adc #{c1}
sta {z1}
//FRAGMENT vbuz1=vbuyy_plus_vbuc1
tya
clc
adc #{c1}
sta {z1}
//FRAGMENT vbuaa=vbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
//FRAGMENT vbuxx=vbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
tax
//FRAGMENT vbuyy=vbuz1_plus_vbuc1
lda #{c1}
clc
adc {z1}
tay
//FRAGMENT vbuz1=vbuaa_bor_vbuc1
ora #{c1}
sta {z1}
//FRAGMENT vbuz1=vbuxx_bor_vbuc1
txa
ora #{c1}
sta {z1}
//FRAGMENT vbuz1=vbuyy_bor_vbuc1
tya
ora #{c1}
sta {z1}
//FRAGMENT vbuaa=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
//FRAGMENT vbuaa=vbuaa_bor_vbuc1
ora #{c1}
//FRAGMENT vbuaa=vbuxx_bor_vbuc1
txa
ora #{c1}
//FRAGMENT vbuaa=vbuyy_bor_vbuc1
tya
ora #{c1}
//FRAGMENT vbuxx=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
tax
//FRAGMENT vbuxx=vbuaa_bor_vbuc1
ora #{c1}
tax
//FRAGMENT vbuxx=vbuxx_bor_vbuc1
txa
ora #{c1}
tax
//FRAGMENT vbuxx=vbuyy_bor_vbuc1
tya
ora #{c1}
tax
//FRAGMENT vbuyy=vbuz1_bor_vbuc1
lda #{c1}
ora {z1}
tay
//FRAGMENT vbuyy=vbuaa_bor_vbuc1
ora #{c1}
tay
//FRAGMENT vbuyy=vbuxx_bor_vbuc1
txa
ora #{c1}
tay
//FRAGMENT vbuyy=vbuyy_bor_vbuc1
tya
ora #{c1}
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
//FRAGMENT vbuaa_lt_vwuz1_then_la1
ldy {z1}+1
bne {la1}
cmp {z1}
bcc {la1}
//FRAGMENT vbuaa=vbuz1_rol_5
lda {z1}
asl
asl
asl
asl
asl
//FRAGMENT vbuxx=vbuz1_rol_5
lda {z1}
asl
asl
asl
asl
asl
tax
//FRAGMENT vbuyy=vbuz1_rol_5
lda {z1}
asl
asl
asl
asl
asl
tay
//FRAGMENT vbuz1=vbuaa_rol_5
asl
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuxx_rol_5
txa
asl
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuyy_rol_5
tya
asl
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuz1
ldy {z1}
lda {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuz1
ldy {z1}
ldx {c1},y
//FRAGMENT vbuyy=pbuc1_derefidx_vbuz1
ldx {z1}
ldy {c1},x
//FRAGMENT vbuz1=pbuc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuxx
lda {c1},x
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=vbuaa
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuxx
ldy {z1}
txa
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=vbuyy
tya
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=vbuz1
tay
lda {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=vbuz1
lda {z1}
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=vbuz1
lda {z1}
sta {c1},y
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
//FRAGMENT vwuz1=pwuc1_derefidx_vbuaa_band_vwuc2
tay
lda {c1},y
and #<{c2}
sta {z1}
lda {c1}+1,y
and #>{c2}
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuxx_band_vwuc2
lda {c1},x
and #<{c2}
sta {z1}
lda {c1}+1,x
and #>{c2}
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuyy_band_vwuc2
lda {c1},y
and #<{c2}
sta {z1}
lda {c1}+1,y
and #>{c2}
sta {z1}+1
//FRAGMENT vbuaa_ge_vbuz1_then_la1
cmp {z1}
bcs {la1}
//FRAGMENT vbsaa=_sbyte_vwuz1
lda {z1}
//FRAGMENT vbsxx=_sbyte_vwuz1
ldx {z1}
//FRAGMENT vbsz1=vbsz2_minus_vbsxx
txa
eor #$ff
sec
adc {z2}
sta {z1}
//FRAGMENT vbsz1=vbsz2_minus_vbsyy
tya
eor #$ff
sec
adc {z2}
sta {z1}
//FRAGMENT vbsz1=vbsxx_minus_vbsz2
txa
sec
sbc {z2}
sta {z1}
//FRAGMENT vbsz1=vbsxx_minus_vbsxx
lda #0
sta {z1}
//FRAGMENT vbsz1=vbsxx_minus_vbsyy
txa
sty $ff
sec
sbc $ff
sta {z1}
//FRAGMENT vbsz1=vbsyy_minus_vbsz2
tya
sec
sbc {z2}
sta {z1}
//FRAGMENT vbsz1=vbsyy_minus_vbsxx
tya
stx $ff
sec
sbc $ff
sta {z1}
//FRAGMENT vbsz1=vbsyy_minus_vbsyy
lda #0
sta {z1}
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
//FRAGMENT vbuz1=pbuc1_derefidx_vbuyy
lda {c1},y
sta {z1}
//FRAGMENT vbuaa=vbuz1_minus_1
lda {z1}
sec
sbc #1
//FRAGMENT vbuaa_lt_vbuz1_then_la1
cmp {z1}
bcc {la1}
//FRAGMENT vwuz1=pwuz2_derefidx_vbuaa
tay
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vwuz1=pwuz2_derefidx_vbuxx
txa
tay
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vwuz1=pwuz2_derefidx_vbuyy
lda ({z2}),y
sta {z1}
iny
lda ({z2}),y
sta {z1}+1
//FRAGMENT vbuz1_le_vbuxx_then_la1
cpx {z1}
bcs {la1}
//FRAGMENT vwuz1=vbuaa_rol__deref_pbuc1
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
//FRAGMENT vwuz1=vbuxx_rol__deref_pbuc1
ldy {c1}
txa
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
//FRAGMENT vwuz1=vbuyy_rol__deref_pbuc1
tya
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
//FRAGMENT vwuz1=vbuxx
txa
sta {z1}
lda #0
sta {z1}+1
//FRAGMENT vbuxx=vbuxx_minus_vbuz1
txa
sec
sbc {z1}
tax
//FRAGMENT vbuz1=vbuz1_minus_vbuaa
eor #$ff
sec
adc {z1}
sta {z1}
//FRAGMENT vbuxx=vbuxx_minus_vbuaa
sta $ff
txa
sec
sbc $ff
tax
//FRAGMENT vbuz1=vbuz1_minus_vbuxx
txa
eor #$ff
sec
adc {z1}
sta {z1}
//FRAGMENT vbuxx=vbuxx_minus_vbuxx
lda #0
tax
//FRAGMENT vbuz1=vbuz1_minus_vbuyy
tya
eor #$ff
sec
adc {z1}
sta {z1}
//FRAGMENT vbuxx=vbuxx_minus_vbuyy
txa
sty $ff
sec
sbc $ff
tax
//FRAGMENT vbuaa=_byte_vduz1
lda {z1}
//FRAGMENT vbuxx=_byte_vduz1
lda {z1}
tax
//FRAGMENT vbuyy=_byte_vduz1
lda {z1}
tay
//FRAGMENT vbuz1=vbuaa_rol_2
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuxx_rol_2
txa
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuyy_rol_2
tya
asl
asl
sta {z1}
//FRAGMENT vbuaa=vbuz1_rol_2
lda {z1}
asl
asl
//FRAGMENT vbuxx=vbuz1_rol_2
lda {z1}
asl
asl
tax
//FRAGMENT vbuyy=vbuz1_rol_2
lda {z1}
asl
asl
tay
//FRAGMENT vduz1=pduc1_derefidx_vbuaa
tay
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
lda {c1}+2,y
sta {z1}+2
lda {c1}+3,y
sta {z1}+3
//FRAGMENT vduz1=pduc1_derefidx_vbuxx
lda {c1},x
sta {z1}
lda {c1}+1,x
sta {z1}+1
lda {c1}+2,x
sta {z1}+2
lda {c1}+3,x
sta {z1}+3
//FRAGMENT vduz1=pduc1_derefidx_vbuyy
lda {c1},y
sta {z1}
lda {c1}+1,y
sta {z1}+1
lda {c1}+2,y
sta {z1}+2
lda {c1}+3,y
sta {z1}+3
//FRAGMENT vbuz1_neq_vbuaa_then_la1
cmp {z1}
bne {la1}
//FRAGMENT vbuxx_neq_vbuz1_then_la1
cpx {z1}
bne {la1}
//FRAGMENT vbuaa=_byte2_vduz1
lda {z1}+2
//FRAGMENT vbuxx=_byte2_vduz1
ldx {z1}+2
//FRAGMENT vbuaa=_byte1_pwuc1_derefidx_vbuz1
ldy {z1}
lda {c1}+1,y
//FRAGMENT vbuxx=_byte1_pwuc1_derefidx_vbuz1
ldx {z1}
lda {c1}+1,x
tax
//FRAGMENT vbuyy=_byte1_pwuc1_derefidx_vbuz1
ldy {z1}
lda {c1}+1,y
tay
//FRAGMENT vbuz1=_byte1_pwuc1_derefidx_vbuaa
tay
lda {c1}+1,y
sta {z1}
//FRAGMENT vbuaa=_byte1_pwuc1_derefidx_vbuaa
tay
lda {c1}+1,y
//FRAGMENT vbuxx=_byte1_pwuc1_derefidx_vbuaa
tax
lda {c1}+1,x
tax
//FRAGMENT vbuyy=_byte1_pwuc1_derefidx_vbuaa
tay
lda {c1}+1,y
tay
//FRAGMENT vbuz1=_byte1_pwuc1_derefidx_vbuxx
lda {c1}+1,x
sta {z1}
//FRAGMENT vbuaa=_byte1_pwuc1_derefidx_vbuxx
lda {c1}+1,x
//FRAGMENT vbuxx=_byte1_pwuc1_derefidx_vbuxx
lda {c1}+1,x
tax
//FRAGMENT vbuyy=_byte1_pwuc1_derefidx_vbuxx
lda {c1}+1,x
tay
//FRAGMENT vbuz1=_byte1_pwuc1_derefidx_vbuyy
lda {c1}+1,y
sta {z1}
//FRAGMENT vbuaa=_byte1_pwuc1_derefidx_vbuyy
lda {c1}+1,y
//FRAGMENT vbuxx=_byte1_pwuc1_derefidx_vbuyy
lda {c1}+1,y
tax
//FRAGMENT vbuyy=_byte1_pwuc1_derefidx_vbuyy
lda {c1}+1,y
tay
//FRAGMENT vbuz1=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuaa=vbuz1_ror_5
lda {z1}
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=vbuz1_ror_5
lda {z1}
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuyy=vbuz1_ror_5
lda {z1}
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=vbuaa_ror_5
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=vbuxx_ror_5
txa
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=vbuyy_ror_5
tya
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuxx_lt_vwuz1_then_la1
lda {z1}+1
bne {la1}
cpx {z1}
bcc {la1}
//FRAGMENT vbuyy_lt_vwuz1_then_la1
lda {z1}+1
bne {la1}
cpy {z1}
bcc {la1}
//FRAGMENT vbuxx_ge_vbuz1_then_la1
cpx {z1}
bcs {la1}
//FRAGMENT vbuxx_lt_vbuz1_then_la1
cpx {z1}
bcc {la1}
//FRAGMENT vbuyy=_byte0_vwuz1
ldy {z1}
//FRAGMENT vbuyy=_byte1_vwuz1
ldy {z1}+1
//FRAGMENT vbuxx_le_vbuz1_then_la1
lda {z1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuz1=vbuxx_minus_1
dex
stx {z1}
//FRAGMENT vbuxx=vbuz1_minus_1
ldx {z1}
dex
//FRAGMENT vbuyy=vbuz1_minus_1
lda {z1}
tay
dey
//FRAGMENT vbuyy=vbuz1
ldy {z1}
//FRAGMENT vbuz1_ge_vbuxx_then_la1
lda {z1}
stx $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuz1_ge_vbuyy_then_la1
lda {z1}
sty $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuxx_ge_vbuyy_then_la1
sty $ff
cpx $ff
bcs  {la1}
//FRAGMENT vbuz1_lt_vbuaa_then_la1
cmp {z1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuz1_lt_vbuxx_then_la1
cpx {z1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuz1_lt_vbuyy_then_la1
cpy {z1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuyy=_byte_vwuz1
ldy {z1}
//FRAGMENT vbuyy_ge_vbuz1_then_la1
cpy {z1}
bcs {la1}
//FRAGMENT vbuaa_neq_vbuz1_then_la1
cmp {z1}
bne {la1}
//FRAGMENT vbuz1_neq_vbuxx_then_la1
cpx {z1}
bne {la1}
//FRAGMENT vbuyy_neq_vbuz1_then_la1
cpy {z1}
bne {la1}
//FRAGMENT vbuz1_neq_vbuyy_then_la1
cpy {z1}
bne {la1}
//FRAGMENT vbsyy=_sbyte_vwuz1
ldy {z1}
//FRAGMENT vbuyy=_byte2_vduz1
ldy {z1}+2
//FRAGMENT vwuz1=vbuyy_word_vbuc1
lda #{c1}
sty {z1}+1
sta {z1}
//FRAGMENT vbuxx_gt_vbuz1_then_la1
cpx {z1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuyy_gt_vbuz1_then_la1
cpy {z1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuz1_gt_vbuxx_then_la1
cpx {z1}
bcc {la1}
//FRAGMENT vbuz1_gt_vbuyy_then_la1
cpy {z1}
bcc {la1}
//FRAGMENT vwuz1=vwuz1_plus_vbuaa
clc
adc {z1}
sta {z1}
bcc !+
inc {z1}+1
!:
//FRAGMENT vbum1=_byte1_pwuc1_derefidx_vbum2
ldy {m2}
lda {c1}+1,y
sta {m1}
//FRAGMENT vbum1=_byte1_pwuc1_derefidx_vbum1
ldy {m1}
lda {c1}+1,y
sta {m1}
//FRAGMENT vbsm1=vbsm1_minus_vbsm2
lda {m1}
sec
sbc {m2}
sta {m1}
//FRAGMENT vduz1=vduc1
lda #<{c1}
sta {z1}
lda #>{c1}
sta {z1}+1
lda #<{c1}>>$10
sta {z1}+2
lda #>{c1}>>$10
sta {z1}+3
//FRAGMENT vduz1_lt_vduc1_then_la1
lda {z1}+3
cmp #>{c1}>>$10
bcc {la1}
bne !+
lda {z1}+2
cmp #<{c1}>>$10
bcc {la1}
bne !+
lda {z1}+1
cmp #>{c1}
bcc {la1}
bne !+
lda {z1}
cmp #<{c1}
bcc {la1}
!:
//FRAGMENT vwuz1_lt_vbuc1_then_la1
lda {z1}+1
bne !+
lda {z1}
cmp #{c1}
bcc {la1}
!:
//FRAGMENT 0_neq_vwuz1_then_la1
lda {z1}
ora {z1}+1
bne {la1}
//FRAGMENT vwuz1=vwuz2_ror_6
lda {z2}
asl
sta $ff
lda {z2}+1
rol
sta {z1}
lda #0
rol
sta {z1}+1
asl $ff
rol {z1}
rol {z1}+1
//FRAGMENT vwuz1_eq_0_then_la1
lda {z1}
ora {z1}+1
beq {la1}
//FRAGMENT vbuz1=vbuz2_band_vbuc1
lda #{c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz1_plus_1
inc {z1}
//FRAGMENT vwuz1_neq_vbuc1_then_la1
lda {z1}+1
bne {la1}
lda {z1}
cmp #{c1}
bne {la1}
//FRAGMENT vduz1=vduz1_plus_vwuc1
clc
lda {z1}
adc #<{c1}
sta {z1}
lda {z1}+1
adc #>{c1}
sta {z1}+1
lda {z1}+2
adc #0
sta {z1}+2
lda {z1}+3
adc #0
sta {z1}+3
//FRAGMENT vbuz1=vbuz2_bor_vbuz3
lda {z2}
ora {z3}
sta {z1}
//FRAGMENT vbuz1=vbuz2_rol_4
lda {z2}
asl
asl
asl
asl
sta {z1}
//FRAGMENT pwuc1_derefidx_vbuz1=vbuc2
lda #{c2}
ldy {z1}
sta {c1},y
lda #0
sta {c1}+1,y
//FRAGMENT vwuz1=vwuz2_minus_pwuc1_derefidx_vbuz3
ldy {z3}
lda {z2}
sec
sbc {c1},y
sta {z1}
lda {z2}+1
sbc {c1}+1,y
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuz2_minus_pwuc2_derefidx_vbuz2
ldy {z2}
lda {c1},y
sec
sbc {c2},y
sta {z1}
lda {c1}+1,y
sbc {c2}+1,y
sta {z1}+1
//FRAGMENT pwuc1_derefidx_vbuz1=_inc_pwuc1_derefidx_vbuz1
ldx {z1}
inc {c1},x
bne !+
inc {c1}+1,x
!:
//FRAGMENT pwuc1_derefidx_vbuz1=pwuc1_derefidx_vbuz1_plus_vwuz2
ldy {z1}
lda {c1},y
clc
adc {z2}
sta {c1},y
lda {c1}+1,y
adc {z2}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuz1=pwuc1_derefidx_vbuz1_minus_vwuz2
ldy {z1}
lda {c1},y
sec
sbc {z2}
sta {c1},y
lda {c1}+1,y
sbc {z2}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuz1=_dec_pwuc1_derefidx_vbuz1
ldx {z1}
lda {c1},x
bne !+
dec {c1}+1,x
!:
dec {c1},x
//FRAGMENT vbuz1=vbuz2_bor_vbuz1
lda {z1}
ora {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz1_rol_4
lda {z1}
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuz1_bor_vbuz2
lda {z1}
ora {z2}
sta {z1}
//FRAGMENT vwuz1=vwuz1_minus_pwuc1_derefidx_vbuz2
ldy {z2}
lda {z1}
sec
sbc {c1},y
sta {z1}
lda {z1}+1
sbc {c1}+1,y
sta {z1}+1
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz2_band_vbuc2
lda #{c2}
ldy {z2}
and {c1},y
sta {z1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_band_vbuz2
lda {z2}
ldy {z1}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_bor_vbuc2
lda #{c2}
ldy {z1}
ora {c1},y
sta {c1},y
//FRAGMENT vwuz1=vbuz2_word_pbuc1_derefidx_vbuz3
lda {z2}
ldy {z3}
sta {z1}+1
lda {c1},y
sta {z1}
//FRAGMENT vwuz1=pbuc1_derefidx_vbuz2_word_pbuc2_derefidx_vbuz2
ldy {z2}
lda {c1},y
sta {z1}+1
lda {c2},y
sta {z1}
//FRAGMENT vboz1=vboz2
lda {z2}
sta {z1}
//FRAGMENT vboz1_then_la1
lda {z1}
cmp #0
bne {la1}
//FRAGMENT vboz1=vbuz2_eq_vbuc1
lda {z2}
eor #{c1}
beq !+
lda #1
!:
eor #1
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
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_band_vbuc2
lda #{c2}
ldy {z1}
and {c1},y
sta {c1},y
//FRAGMENT vbuz1=pbuc1_derefidx_vbuz1_band_vbuc2
lda #{c2}
ldy {z1}
and {c1},y
sta {z1}
//FRAGMENT vbuz1=vbuz1_band_vbuc1
lda #{c1}
and {z1}
sta {z1}
//FRAGMENT vboz1=vbuz1_eq_vbuc1
lda {z1}
eor #{c1}
beq !+
lda #1
!:
eor #1
sta {z1}
//FRAGMENT vbum1=pbuc1_derefidx_vbum2_ror_5
ldy {m2}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {m1}
//FRAGMENT vwum1=pbuc1_derefidx_vbum2_word_pbuc2_derefidx_vbum2
ldy {m2}
lda {c1},y
sta {m1}+1
lda {c2},y
sta {m1}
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
//FRAGMENT vwum1=vbum2_word_pbuc1_derefidx_vbum3
lda {m2}
ldy {m3}
sta {m1}+1
lda {c1},y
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
//FRAGMENT pprz1=pprz2
lda {z2}
sta {z1}
lda {z2}+1
sta {z1}+1
//FRAGMENT vbuz1_le_vbuc1_then_la1
lda #{c1}
cmp {z1}
bcs {la1}
//FRAGMENT vbsz1=vbsz1_minus_vbsz2
lda {z1}
sec
sbc {z2}
sta {z1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbum1
ldy {m1}
lda {c2},y
sta {c1}
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuz2
ldy {z2}
lda {c2},y
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc2_derefidx_vbuz1
ldx {z1}
tay
lda {c2},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuz1
ldy {z1}
lda {c2},y
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuz1
ldx {z1}
lda {c2},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuxx
lda {c2},x
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc2_derefidx_vbuxx
tay
lda {c2},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx
lda {c2},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx
lda {c2},x
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuyy
lda {c2},y
ldy {z1}
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc2_derefidx_vbuyy
tax
lda {c2},y
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy
lda {c2},y
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuyy
lda {c2},y
sta {c1},y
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
//FRAGMENT vbuz1=vbuz2_bor_vbuxx
txa
ora {z2}
sta {z1}
//FRAGMENT vbuz1=vbuz2_bor_vbuyy
tya
ora {z2}
sta {z1}
//FRAGMENT vbuz1=vbuaa_bor_vbuz2
ora {z2}
sta {z1}
//FRAGMENT vbuz1=vbuaa_bor_vbuxx
stx $ff
ora $ff
sta {z1}
//FRAGMENT vbuz1=vbuaa_bor_vbuyy
sty $ff
ora $ff
sta {z1}
//FRAGMENT vbuz1=vbuxx_bor_vbuz2
txa
ora {z2}
sta {z1}
//FRAGMENT vbuz1=vbuxx_bor_vbuxx
stx {z1}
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
//FRAGMENT vbuz1=vbuxx_rol_4
txa
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuz1=vbuyy_rol_4
tya
asl
asl
asl
asl
sta {z1}
//FRAGMENT vbuaa=vbuz1_bor_vbuz2
lda {z1}
ora {z2}
//FRAGMENT vbuxx=vbuz1_bor_vbuz2
lda {z1}
ora {z2}
tax
//FRAGMENT vbuyy=vbuz1_bor_vbuz2
lda {z1}
ora {z2}
tay
//FRAGMENT vbuaa=vbuxx_bor_vbuz1
txa
ora {z1}
//FRAGMENT vbuxx=vbuxx_bor_vbuz1
txa
ora {z1}
tax
//FRAGMENT vbuyy=vbuxx_bor_vbuz1
txa
ora {z1}
tay
//FRAGMENT vbuz1=vbuyy_bor_vbuz2
tya
ora {z2}
sta {z1}
//FRAGMENT vbuaa=vbuyy_bor_vbuz1
tya
ora {z1}
//FRAGMENT vbuxx=vbuyy_bor_vbuz1
tya
ora {z1}
tax
//FRAGMENT vbuyy=vbuyy_bor_vbuz1
tya
ora {z1}
tay
//FRAGMENT vbuz1=vbuz2_bor_vbuaa
ora {z2}
sta {z1}
//FRAGMENT vbuaa=vbuz1_bor_vbuaa
ora {z1}
//FRAGMENT vbuxx=vbuz1_bor_vbuaa
ora {z1}
tax
//FRAGMENT vbuyy=vbuz1_bor_vbuaa
ora {z1}
tay
//FRAGMENT vbuz1=vbuxx_bor_vbuaa
stx $ff
ora $ff
sta {z1}
//FRAGMENT vbuz1=vbuyy_bor_vbuaa
sty $ff
ora $ff
sta {z1}
//FRAGMENT vbuaa=vbuz1_bor_vbuxx
txa
ora {z1}
//FRAGMENT vbuxx=vbuz1_bor_vbuxx
txa
ora {z1}
tax
//FRAGMENT vbuyy=vbuz1_bor_vbuxx
txa
ora {z1}
tay
//FRAGMENT vwuz1=vwuz2_minus_pwuc1_derefidx_vbuxx
lda {z2}
sec
sbc {c1},x
sta {z1}
lda {z2}+1
sbc {c1}+1,x
sta {z1}+1
//FRAGMENT vwuz1=vwuz2_minus_pwuc1_derefidx_vbuyy
lda {z2}
sec
sbc {c1},y
sta {z1}
lda {z2}+1
sbc {c1}+1,y
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuxx_minus_pwuc2_derefidx_vbuxx
lda {c1},x
sec
sbc {c2},x
sta {z1}
lda {c1}+1,x
sbc {c2}+1,x
sta {z1}+1
//FRAGMENT vwuz1=pwuc1_derefidx_vbuyy_minus_pwuc2_derefidx_vbuyy
lda {c1},y
sec
sbc {c2},y
sta {z1}
lda {c1}+1,y
sbc {c2}+1,y
sta {z1}+1
//FRAGMENT vwuz1=pbuc1_derefidx_vbuaa_word_pbuc2_derefidx_vbuaa
tay
lda {c1},y
sta {z1}+1
lda {c2},y
sta {z1}
//FRAGMENT vwuz1=pbuc1_derefidx_vbuxx_word_pbuc2_derefidx_vbuxx
lda {c1},x
sta {z1}+1
lda {c2},x
sta {z1}
//FRAGMENT vwuz1=pbuc1_derefidx_vbuyy_word_pbuc2_derefidx_vbuyy
lda {c1},y
sta {z1}+1
lda {c2},y
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
sta {z1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuz1_band_vbuc2
lda #{c2}
ldy {z1}
and {c1},y
//FRAGMENT vbuaa=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
//FRAGMENT vbuxx=pbuc1_derefidx_vbuz1_band_vbuc2
lda #{c2}
ldx {z1}
and {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuaa_band_vbuc2
tax
lda #{c2}
and {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
tax
//FRAGMENT vbuyy=pbuc1_derefidx_vbuz1_band_vbuc2
lda #{c2}
ldy {z1}
and {c1},y
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
tay
//FRAGMENT vwuz1=vbuz2_word_pbuc1_derefidx_vbuxx
lda {z2}
sta {z1}+1
lda {c1},x
sta {z1}
//FRAGMENT vwuz1=vbuz2_word_pbuc1_derefidx_vbuyy
lda {z2}
sta {z1}+1
lda {c1},y
sta {z1}
//FRAGMENT vwuz1=vbuaa_word_pbuc1_derefidx_vbuz2
ldy {z2}
sta {z1}+1
lda {c1},y
sta {z1}
//FRAGMENT vwuz1=vbuaa_word_pbuc1_derefidx_vbuxx
sta {z1}+1
lda {c1},x
sta {z1}
//FRAGMENT vwuz1=vbuaa_word_pbuc1_derefidx_vbuyy
sta {z1}+1
lda {c1},y
sta {z1}
//FRAGMENT vwuz1=vbuxx_word_pbuc1_derefidx_vbuz2
ldy {z2}
lda {c1},y
stx {z1}+1
sta {z1}
//FRAGMENT vwuz1=vbuxx_word_pbuc1_derefidx_vbuxx
lda {c1},x
stx {z1}+1
sta {z1}
//FRAGMENT vwuz1=vbuxx_word_pbuc1_derefidx_vbuyy
lda {c1},y
stx {z1}+1
sta {z1}
//FRAGMENT vwuz1=vbuyy_word_pbuc1_derefidx_vbuz2
ldx {z2}
lda {c1},x
sty {z1}+1
sta {z1}
//FRAGMENT vwuz1=vbuyy_word_pbuc1_derefidx_vbuxx
lda {c1},x
sty {z1}+1
sta {z1}
//FRAGMENT vwuz1=vbuyy_word_pbuc1_derefidx_vbuyy
lda {c1},y
sty {z1}+1
sta {z1}
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_plus_vwuz1
tay
lda {c1},y
clc
adc {z1}
sta {c1},y
lda {c1}+1,y
adc {z1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_plus_vwuz1
clc
lda {c1},x
adc {z1}
sta {c1},x
lda {c1}+1,x
adc {z1}+1
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_plus_vwuz1
lda {c1},y
clc
adc {z1}
sta {c1},y
lda {c1}+1,y
adc {z1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_minus_vwuz1
lda {c1},x
sec
sbc {z1}
sta {c1},x
lda {c1}+1,x
sbc {z1}+1
sta {c1}+1,x
//FRAGMENT pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_minus_vwuz1
lda {c1},y
sec
sbc {z1}
sta {c1},y
lda {c1}+1,y
sbc {z1}+1
sta {c1}+1,y
//FRAGMENT pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_minus_vwuz1
tay
lda {c1},y
sec
sbc {z1}
sta {c1},y
lda {c1}+1,y
sbc {z1}+1
sta {c1}+1,y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_band_vbuaa
ldy {z1}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_band_vbuxx
ldy {z1}
txa
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuz1=pbuc1_derefidx_vbuz1_band_vbuyy
tya
ldy {z1}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbuz1
lda {c1},x
and {z1}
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
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbuz1
lda {c1},y
and {z1}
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
//FRAGMENT vbuz1=vbuaa_band_vbuc1
and #{c1}
sta {z1}
//FRAGMENT vbuaa=vbuaa_band_vbuc1
and #{c1}
//FRAGMENT vbuxx=vbuaa_band_vbuc1
and #{c1}
tax
//FRAGMENT vbuyy=vbuaa_band_vbuc1
and #{c1}
tay
//FRAGMENT vbuz1=vbuxx_band_vbuc1
txa
and #{c1}
sta {z1}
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
//FRAGMENT vbuz1=vbuyy_band_vbuc1
tya
and #{c1}
sta {z1}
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
//FRAGMENT vboz1=vboaa
sta {z1}
//FRAGMENT vboaa_then_la1
cmp #0
bne {la1}
//FRAGMENT vbsz1=vbsz2_minus_vbsaa
eor #$ff
sec
adc {z2}
sta {z1}
//FRAGMENT vbsz1=vbsxx_minus_vbsaa
sta $ff
txa
sec
sbc $ff
sta {z1}
//FRAGMENT vbsz1=vbsyy_minus_vbsaa
sta $ff
tya
sec
sbc $ff
sta {z1}
//FRAGMENT vboz1=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
sta {z1}
//FRAGMENT vboz1=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
sta {z1}
//FRAGMENT vboz1=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
sta {z1}
//FRAGMENT vboaa=vbuz1_eq_vbuc1
lda {z1}
eor #{c1}
beq !+
lda #1
!:
eor #1
//FRAGMENT vboaa=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
//FRAGMENT vboaa=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
//FRAGMENT vboaa=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
//FRAGMENT vboxx=vbuz1_eq_vbuc1
lda {z1}
eor #{c1}
beq !+
lda #1
!:
eor #1
tax
//FRAGMENT vboxx=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
tax
//FRAGMENT vboxx=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
tax
//FRAGMENT vboxx=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
tax
//FRAGMENT vboyy=vbuz1_eq_vbuc1
lda {z1}
eor #{c1}
beq !+
lda #1
!:
eor #1
tay
//FRAGMENT vboyy=vbuaa_eq_vbuc1
eor #{c1}
beq !+
lda #1
!:
eor #1
tay
//FRAGMENT vboyy=vbuxx_eq_vbuc1
lda #1
cpx #{c1}
beq !+
lda #0
!:
tay
//FRAGMENT vboyy=vbuyy_eq_vbuc1
lda #1
cpy #{c1}
beq !+
lda #0
!:
tay
//FRAGMENT pbuc1_derefidx_vbuaa=pbuc1_derefidx_vbuaa_band_vbuc2
tay
lda #{c2}
and {c1},y
sta {c1},y
//FRAGMENT pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_band_vbuc2
lda #{c2}
and {c1},x
sta {c1},x
//FRAGMENT pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuyy_band_vbuc2
lda #{c2}
and {c1},y
sta {c1},y
//FRAGMENT vboz1=vboxx
txa
sta {z1}
//FRAGMENT vboz1=vboyy
tya
sta {z1}
//FRAGMENT vboaa=vboz1
lda {z1}
//FRAGMENT vboaa=vboxx
txa
//FRAGMENT vboxx=vboaa
tax
//FRAGMENT vboxx_then_la1
cpx #0
bne {la1}
//FRAGMENT vboyy=vboaa
tay
//FRAGMENT vboyy_then_la1
cpy #0
bne {la1}
//FRAGMENT vboxx=vboz1
ldx {z1}
//FRAGMENT vboyy=vboz1
ldy {z1}
//FRAGMENT vbuaa=vbuaa_bor_vbuz1
ora {z1}
//FRAGMENT vbuxx=vbuaa_bor_vbuz1
ora {z1}
tax
//FRAGMENT vbuyy=vbuaa_bor_vbuz1
ora {z1}
tay
//FRAGMENT vbuz1=vbuyy_bor_vbuxx
txa
sty $ff
ora $ff
sta {z1}
//FRAGMENT vbuz1=vbuxx_bor_vbuyy
txa
sty $ff
ora $ff
sta {z1}
//FRAGMENT vbuaa=vbuz1_bor_vbuyy
tya
ora {z1}
//FRAGMENT vbuxx=vbuz1_bor_vbuyy
tya
ora {z1}
tax
//FRAGMENT vbuyy=vbuz1_bor_vbuyy
tya
ora {z1}
tay
//FRAGMENT vboaa=vboyy
tya
//FRAGMENT vbsz1=vbsz1_minus_vbsaa
eor #$ff
sec
adc {z1}
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuaa_ror_5
tay
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuxx_ror_5
lda {c1},x
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuz1=pbuc1_derefidx_vbuyy_ror_5
lda {c1},y
lsr
lsr
lsr
lsr
lsr
sta {z1}
//FRAGMENT vbuaa=pbuc1_derefidx_vbuz1_ror_5
ldy {z1}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=pbuc1_derefidx_vbuaa_ror_5
tay
lda {c1},y
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=pbuc1_derefidx_vbuxx_ror_5
lda {c1},x
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuaa=pbuc1_derefidx_vbuyy_ror_5
lda {c1},y
lsr
lsr
lsr
lsr
lsr
//FRAGMENT vbuxx=pbuc1_derefidx_vbuz1_ror_5
ldx {z1}
lda {c1},x
lsr
lsr
lsr
lsr
lsr
tax
//FRAGMENT vbuxx=pbuc1_derefidx_vbuaa_ror_5
tax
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
//FRAGMENT vbuyy=pbuc1_derefidx_vbuz1_ror_5
ldy {z1}
lda {c1},y
lsr
lsr
lsr
lsr
lsr
tay
//FRAGMENT vbuyy=pbuc1_derefidx_vbuaa_ror_5
tay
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
//FRAGMENT vbuz1=_dec_vbuz1
dec {z1}
//FRAGMENT _deref_pbuc1=pbuc2_derefidx_vbuz1
ldy {z1}
lda {c2},y
sta {c1}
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
//FRAGMENT vbuxx=_dec_vbuxx
dex
//FRAGMENT vbuyy=_dec_vbuyy
dey
//FRAGMENT _deref_pwuc1=_deref_pwuc1_plus__deref_pwuc2
clc
lda {c1}
adc {c2}
sta {c1}
lda {c1}+1
adc {c2}+1
sta {c1}+1
//FRAGMENT vwuz1=_deref_pwuc1_plus__deref_pwuc2
lda {c1}
clc
adc {c2}
sta {z1}
lda {c1}+1
adc {c2}+1
sta {z1}+1
//FRAGMENT _deref_pbuc1_eq__deref_pbuc2_then_la1
lda {c1}
cmp {c2}
beq {la1}
//FRAGMENT vwuz1=_dec_vwuz2
lda {z2}
sec
sbc #1
sta {z1}
lda {z2}+1
sbc #0
sta {z1}+1
//FRAGMENT _deref_pbuc1_gt__deref_pbuc2_then_la1
lda {c2}
cmp {c1}
bcc {la1}
//FRAGMENT vbuz1=vbuaa_minus_1
sec
sbc #1
sta {z1}
//FRAGMENT vbuz1=vbuyy_minus_1
tya
sec
sbc #1
sta {z1}
//FRAGMENT vbuaa=vbuaa_minus_1
sec
sbc #1
//FRAGMENT vbuaa=vbuyy_minus_1
tya
sec
sbc #1
//FRAGMENT vbuxx=vbuaa_minus_1
tax
dex
//FRAGMENT vbuxx=vbuxx_minus_1
dex
//FRAGMENT vbuxx=vbuyy_minus_1
tya
tax
dex
//FRAGMENT vbuyy=vbuaa_minus_1
tay
dey
//FRAGMENT vbuyy=vbuyy_minus_1
tya
tay
dey
//FRAGMENT vbuz1=vbuz2_minus_2
lda {z2}
sec
sbc #2
sta {z1}
//FRAGMENT vbuaa=vbuz1_minus_2
lda {z1}
sec
sbc #2
//FRAGMENT vbuxx=vbuz1_minus_2
ldx {z1}
dex
dex
//FRAGMENT vbuz1=vbuxx_minus_2
dex
dex
stx {z1}
//FRAGMENT vbuaa=vbuxx_minus_2
txa
sec
sbc #2
//FRAGMENT vbuyy=vbuz1_minus_2
ldy {z1}
dey
dey
//FRAGMENT vbuyy=vbuxx_minus_2
txa
sec
sbc #2
tay
//FRAGMENT _deref_pbuc1_le__deref_pbuc2_then_la1
lda {c2}
cmp {c1}
bcs {la1}
//FRAGMENT vbuz1=_deref_pbuc1_plus_1
lda {c1}
inc
sta {z1}
//FRAGMENT vbuaa=_deref_pbuc1_plus_1
lda {c1}
inc
//FRAGMENT vbuxx=_deref_pbuc1_plus_1
ldx {c1}
inx
//FRAGMENT vbuyy=_deref_pbuc1_plus_1
ldy {c1}
iny
//FRAGMENT vbuz1=_dec_vbuz2
ldy {z2}
dey
sty {z1}
//FRAGMENT vbuz1=_dec_vbuxx
dex
stx {z1}
//FRAGMENT vbuz1=_dec_vbuyy
dey
sty {z1}
//FRAGMENT vbuxx=_dec_vbuz1
ldx {z1}
dex
//FRAGMENT vbuxx=_dec_vbuyy
tya
tax
dex
//FRAGMENT vbuyy=_dec_vbuz1
ldy {z1}
dey
//FRAGMENT vbuyy=_dec_vbuxx
txa
tay
dey
//FRAGMENT vbuyy_le_vbuz1_then_la1
lda {z1}
sty $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuz1=_deref_pbuc1_minus__deref_pbuc2
lda {c1}
sec
sbc {c2}
sta {z1}
//FRAGMENT vbuz1=vbuz2_rol__deref_pbuc1
lda {z2}
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vwuz1=_deref_pwuc1_plus_vbuz2
lda {z2}
clc
adc {c1}
sta {z1}
lda #0
adc {c1}+1
sta {z1}+1
//FRAGMENT vbuz1_gt_0_then_la1
lda {z1}
bne {la1}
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
//FRAGMENT vbuz1=vbuaa_rol__deref_pbuc1
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=vbuxx_rol__deref_pbuc1
ldy {c1}
txa
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=vbuyy_rol__deref_pbuc1
tya
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuaa=vbuz1_rol__deref_pbuc1
lda {z1}
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuaa=vbuaa_rol__deref_pbuc1
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuaa=vbuxx_rol__deref_pbuc1
ldy {c1}
txa
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuaa=vbuyy_rol__deref_pbuc1
tya
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuz1_rol__deref_pbuc1
lda {z1}
ldx {c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuxx=vbuaa_rol__deref_pbuc1
ldx {c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuxx=vbuxx_rol__deref_pbuc1
txa
ldx {c1}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuxx=vbuyy_rol__deref_pbuc1
ldx {c1}
tya
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuz1_rol__deref_pbuc1
lda {z1}
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuyy=vbuaa_rol__deref_pbuc1
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuyy=vbuxx_rol__deref_pbuc1
ldy {c1}
txa
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuyy=vbuyy_rol__deref_pbuc1
tya
ldy {c1}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vwuz1=_deref_pwuc1_plus_vbuaa
clc
adc {c1}
sta {z1}
lda #0
adc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=_deref_pwuc1_plus_vbuxx
txa
clc
adc {c1}
sta {z1}
lda #0
adc {c1}+1
sta {z1}+1
//FRAGMENT vwuz1=_deref_pwuc1_plus_vbuyy
tya
clc
adc {c1}
sta {z1}
lda #0
adc {c1}+1
sta {z1}+1
//FRAGMENT vbuxx_gt_0_then_la1
cpx #0
bne {la1}
//FRAGMENT vbuz1=_deref_pbuc1_rol__deref_pbuc2
lda {c1}
ldy {c2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1_gt__deref_pbuc1_then_la1
lda {c1}
cmp {z1}
bcc {la1}
//FRAGMENT vbuaa=_deref_pbuc1_rol__deref_pbuc2
lda {c1}
ldy {c2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuxx=_deref_pbuc1_rol__deref_pbuc2
lda {c1}
ldx {c2}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=_deref_pbuc1_rol__deref_pbuc2
lda {c1}
ldy {c2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuxx_gt__deref_pbuc1_then_la1
cpx {c1}
beq !+
bcs {la1}
!:
//FRAGMENT vbuz1=vbuz2_plus_1
lda {z2}
inc
sta {z1}
//FRAGMENT vbuz1=vbuaa_plus_1
inc
sta {z1}
//FRAGMENT vbuz1=vbuxx_plus_1
inx
stx {z1}
//FRAGMENT vbuz1=vbuz2_band__deref_pbuc1
lda {c1}
and {z2}
sta {z1}
//FRAGMENT vbuz1=vbuxx_band__deref_pbuc1
txa
and {c1}
sta {z1}
//FRAGMENT vbuz1=vbuyy_band__deref_pbuc1
tya
and {c1}
sta {z1}
//FRAGMENT vbuaa=vbuz1_band__deref_pbuc1
lda {c1}
and {z1}
//FRAGMENT vbuaa=vbuxx_band__deref_pbuc1
txa
and {c1}
//FRAGMENT vbuaa=vbuyy_band__deref_pbuc1
tya
and {c1}
//FRAGMENT vbuxx=vbuz1_band__deref_pbuc1
lda {c1}
and {z1}
tax
//FRAGMENT vbuxx=vbuxx_band__deref_pbuc1
txa
and {c1}
tax
//FRAGMENT vbuxx=vbuyy_band__deref_pbuc1
tya
and {c1}
tax
//FRAGMENT vbuyy=vbuz1_band__deref_pbuc1
lda {c1}
and {z1}
tay
//FRAGMENT vbuyy=vbuxx_band__deref_pbuc1
txa
and {c1}
tay
//FRAGMENT vbuyy=vbuyy_band__deref_pbuc1
tya
and {c1}
tay
//FRAGMENT vbuz1=vbuc1_rol__deref_pbuc2
lda #{c1}
ldy {c2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
sta {z1}
//FRAGMENT vbuz1=vbuz2_ror_7
lda {z2}
rol
rol
and #$01
sta {z1}
//FRAGMENT vbuaa=vbuc1_rol__deref_pbuc2
lda #{c1}
ldy {c2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
//FRAGMENT vbuxx=vbuc1_rol__deref_pbuc2
lda #{c1}
ldx {c2}
cpx #0
beq !e+
!:
asl
dex
bne !-
!e:
tax
//FRAGMENT vbuyy=vbuc1_rol__deref_pbuc2
lda #{c1}
ldy {c2}
cpy #0
beq !e+
!:
asl
dey
bne !-
!e:
tay
//FRAGMENT vbuz1=vbuaa_ror_7
rol
rol
and #$01
sta {z1}
//FRAGMENT vbuz1=vbuxx_ror_7
txa
rol
rol
and #$01
sta {z1}
//FRAGMENT vbuz1=vbuyy_ror_7
tya
rol
rol
and #$01
sta {z1}
//FRAGMENT vbuaa=vbuz1_ror_7
lda {z1}
rol
rol
and #$01
//FRAGMENT vbuaa=vbuaa_ror_7
rol
rol
and #$01
//FRAGMENT vbuaa=vbuxx_ror_7
txa
rol
rol
and #$01
//FRAGMENT vbuaa=vbuyy_ror_7
tya
rol
rol
and #$01
//FRAGMENT vbuxx=vbuz1_ror_7
lda {z1}
rol
rol
and #$01
tax
//FRAGMENT vbuxx=vbuaa_ror_7
rol
rol
and #$01
tax
//FRAGMENT vbuxx=vbuxx_ror_7
txa
rol
rol
and #$01
tax
//FRAGMENT vbuxx=vbuyy_ror_7
tya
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
//FRAGMENT vbuyy=vbuaa_ror_7
rol
rol
and #$01
tay
//FRAGMENT vbuyy=vbuxx_ror_7
txa
rol
rol
and #$01
tay
//FRAGMENT vbuyy=vbuyy_ror_7
tya
rol
rol
and #$01
tay
//FRAGMENT vbuaa_le_vbuc1_then_la1
cmp #{c1}
bcc {la1}
beq {la1}
//FRAGMENT vbuxx_le_vbuc1_then_la1
cpx #{c1}
bcc {la1}
beq {la1}
//FRAGMENT vbuyy_le_vbuc1_then_la1
cpy #{c1}
bcc {la1}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1
ldx {z1}
inc {c1},x
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuc2_then_la1
ldy {z1}
lda {c1},y
cmp #{c2}
beq {la1}
//FRAGMENT vduz1=_inc_vduz1
inc {z1}
bne !+
inc {z1}+1
bne !+
inc {z1}+2
bne !+
inc {z1}+3
!:
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuz2_then_la1
ldy {z1}
lda {c1},y
cmp {z2}
beq {la1}
//FRAGMENT vbuz1=vbuz2_minus_vbuz3
lda {z2}
sec
sbc {z3}
sta {z1}
//FRAGMENT vbuaa_le_vbuz1_then_la1
ldy {z1}
sta $ff
cpy $ff
bcs {la1}
//FRAGMENT pbuc1_derefidx_vbuaa_eq_vbuz1_then_la1
tay
lda {c1},y
cmp {z1}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_eq_vbuz1_then_la1
lda {c1},x
cmp {z1}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_vbuz1_then_la1
lda {c1},y
cmp {z1}
beq {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuaa_then_la1
ldx {z1}
tay
lda {c1},x
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuaa_eq_vbuaa_then_la1
tax
lda {c1},x
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_eq_vbuaa_then_la1
tay
lda {c1},x
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_vbuaa_then_la1
tax
lda {c1},y
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuxx_then_la1
ldy {z1}
lda {c1},y
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuaa_eq_vbuxx_then_la1
tay
lda {c1},y
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_eq_vbuxx_then_la1
lda {c1},x
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_vbuxx_then_la1
lda {c1},y
tay
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuz1_eq_vbuyy_then_la1
ldx {z1}
lda {c1},x
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuaa_eq_vbuyy_then_la1
tax
lda {c1},x
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuxx_eq_vbuyy_then_la1
lda {c1},x
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT pbuc1_derefidx_vbuyy_eq_vbuyy_then_la1
lda {c1},y
tax
sty $ff
cpx $ff
beq  {la1}
//FRAGMENT vbuz1=vbuaa_minus_vbuz2
sec
sbc {z2}
sta {z1}
//FRAGMENT vbuz1=vbuxx_minus_vbuz2
txa
sec
sbc {z2}
sta {z1}
//FRAGMENT vbuz1=vbuyy_minus_vbuz2
tya
sec
sbc {z2}
sta {z1}
//FRAGMENT vbuaa=vbuz1_minus_vbuz2
lda {z1}
sec
sbc {z2}
//FRAGMENT vbuaa=vbuaa_minus_vbuz1
sec
sbc {z1}
//FRAGMENT vbuaa=vbuxx_minus_vbuz1
txa
sec
sbc {z1}
//FRAGMENT vbuaa=vbuyy_minus_vbuz1
tya
sec
sbc {z1}
//FRAGMENT vbuxx=vbuz1_minus_vbuz2
lda {z1}
sec
sbc {z2}
tax
//FRAGMENT vbuxx=vbuaa_minus_vbuz1
sec
sbc {z1}
tax
//FRAGMENT vbuxx=vbuyy_minus_vbuz1
tya
sec
sbc {z1}
tax
//FRAGMENT vbuyy=vbuz1_minus_vbuz2
lda {z1}
sec
sbc {z2}
tay
//FRAGMENT vbuyy=vbuaa_minus_vbuz1
sec
sbc {z1}
tay
//FRAGMENT vbuyy=vbuxx_minus_vbuz1
txa
sec
sbc {z1}
tay
//FRAGMENT vbuyy=vbuyy_minus_vbuz1
tya
sec
sbc {z1}
tay
//FRAGMENT vbuz1=vbuz2_minus_vbuxx
txa
eor #$ff
sec
adc {z2}
sta {z1}
//FRAGMENT vbuz1=vbuaa_minus_vbuxx
stx $ff
sec
sbc $ff
sta {z1}
//FRAGMENT vbuz1=vbuxx_minus_vbuxx
lda #0
sta {z1}
//FRAGMENT vbuz1=vbuyy_minus_vbuxx
tya
stx $ff
sec
sbc $ff
sta {z1}
//FRAGMENT vbuaa=vbuz1_minus_vbuxx
txa
eor #$ff
sec
adc {z1}
//FRAGMENT vbuaa=vbuaa_minus_vbuxx
stx $ff
sec
sbc $ff
//FRAGMENT vbuaa=vbuxx_minus_vbuxx
lda #0
//FRAGMENT vbuaa=vbuyy_minus_vbuxx
tya
stx $ff
sec
sbc $ff
//FRAGMENT vbuxx=vbuz1_minus_vbuxx
txa
eor #$ff
sec
adc {z1}
tax
//FRAGMENT vbuxx=vbuaa_minus_vbuxx
stx $ff
sec
sbc $ff
tax
//FRAGMENT vbuxx=vbuyy_minus_vbuxx
tya
stx $ff
sec
sbc $ff
tax
//FRAGMENT vbuyy=vbuz1_minus_vbuxx
txa
eor #$ff
sec
adc {z1}
tay
//FRAGMENT vbuyy=vbuaa_minus_vbuxx
stx $ff
sec
sbc $ff
tay
//FRAGMENT vbuyy=vbuxx_minus_vbuxx
lda #0
tay
//FRAGMENT vbuyy=vbuyy_minus_vbuxx
tya
stx $ff
sec
sbc $ff
tay
//FRAGMENT vbuz1=vbuz2_minus_vbuyy
tya
eor #$ff
sec
adc {z2}
sta {z1}
//FRAGMENT vbuz1=vbuaa_minus_vbuyy
sty $ff
sec
sbc $ff
sta {z1}
//FRAGMENT vbuz1=vbuxx_minus_vbuyy
txa
sty $ff
sec
sbc $ff
sta {z1}
//FRAGMENT vbuz1=vbuyy_minus_vbuyy
lda #0
sta {z1}
//FRAGMENT vbuaa=vbuz1_minus_vbuyy
tya
eor #$ff
sec
adc {z1}
//FRAGMENT vbuaa=vbuaa_minus_vbuyy
sty $ff
sec
sbc $ff
//FRAGMENT vbuaa=vbuxx_minus_vbuyy
txa
sty $ff
sec
sbc $ff
//FRAGMENT vbuaa=vbuyy_minus_vbuyy
lda #0
//FRAGMENT vbuxx=vbuz1_minus_vbuyy
tya
eor #$ff
sec
adc {z1}
tax
//FRAGMENT vbuxx=vbuaa_minus_vbuyy
sty $ff
sec
sbc $ff
tax
//FRAGMENT vbuxx=vbuyy_minus_vbuyy
lda #0
tax
//FRAGMENT vbuyy=vbuz1_minus_vbuyy
tya
eor #$ff
sec
adc {z1}
tay
//FRAGMENT vbuyy=vbuaa_minus_vbuyy
sty $ff
sec
sbc $ff
tay
//FRAGMENT vbuyy=vbuxx_minus_vbuyy
txa
sty $ff
sec
sbc $ff
tay
//FRAGMENT vbuyy=vbuyy_minus_vbuyy
lda #0
tay
//FRAGMENT vbuz1=vbuz2_minus_vbuaa
eor #$ff
sec
adc {z2}
sta {z1}
//FRAGMENT vbuxx=vbuz1_minus_vbuaa
eor #$ff
sec
adc {z1}
tax
//FRAGMENT vbuyy=vbuz1_minus_vbuaa
eor #$ff
sec
adc {z1}
tay
//FRAGMENT vbuz1=vbuxx_minus_vbuaa
sta $ff
txa
sec
sbc $ff
sta {z1}
//FRAGMENT vbuyy=vbuxx_minus_vbuaa
sta $ff
txa
sec
sbc $ff
tay
//FRAGMENT vbuz1=vbuyy_minus_vbuaa
sta $ff
tya
sec
sbc $ff
sta {z1}
//FRAGMENT vbuxx=vbuyy_minus_vbuaa
sta $ff
tya
sec
sbc $ff
tax
//FRAGMENT vbuyy=vbuyy_minus_vbuaa
sta $ff
tya
sec
sbc $ff
tay
//FRAGMENT vbuz1_le_vbuaa_then_la1
cmp {z1}
bcs {la1}
//FRAGMENT vbuyy_lt_vbuz1_then_la1
cpy {z1}
bcc {la1}
//FRAGMENT vbuyy_le_vbuaa_then_la1
sty $ff
cmp $ff
bcs {la1}
//FRAGMENT vbuyy_le_vbuxx_then_la1
sty $ff
cpx $ff
bcs  {la1}
//FRAGMENT vbuaa=vbuz1_plus_1
lda {z1}
inc
//FRAGMENT vbuxx=vbuz1_plus_1
ldx {z1}
inx
//FRAGMENT vbuaa=vbuz1_minus_vbuaa
eor #$ff
sec
adc {z1}
//FRAGMENT vbuz1=vbuaa_minus_vbuaa
lda #0
sta {z1}
//FRAGMENT vbuaa=vbuaa_minus_vbuaa
lda #0
//FRAGMENT vbuxx=vbuaa_minus_vbuaa
lda #0
tax
//FRAGMENT vbuyy=vbuaa_minus_vbuaa
lda #0
tay
//FRAGMENT vbuaa=vbuxx_minus_vbuaa
sta $ff
txa
sec
sbc $ff
//FRAGMENT vbuaa=vbuyy_minus_vbuaa
sta $ff
tya
sec
sbc $ff
//FRAGMENT vbuyy=vbuz1_plus_1
ldy {z1}
iny
//FRAGMENT vbuz1_le_vbuyy_then_la1
cpy {z1}
bcs {la1}
//FRAGMENT vbuz1=vbuz2_minus_vbuz1
lda {z2}
sec
sbc {z1}
sta {z1}
//FRAGMENT vbuz1=vbuz1_minus_1
dec {z1}
