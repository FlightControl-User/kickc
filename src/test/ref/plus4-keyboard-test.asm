  // Commodore 16 / Plus/4 executable PRG file
.file [name="plus4-keyboard-test.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$1001]
.segmentdef Code [start=$100d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test reading keyboard port on the TED of the Plus/4
/// @file
/// C standard library string.h
///
/// Functions to manipulate C strings and arrays.
/// NULL pointer
  // Global constants and variables

    // constants
  // Keyboard latch
  .label KEYBOARD_INPUT = $ff08
  // Keyboard scan
  .label KEYBOARD_SCAN = $fd30
  // Default address of screen character matrix
  .label DEFAULT_SCREEN = $c00

    // variables

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $400
  .label str = DEFAULT_SCREEN
  .label end = str+num

    // variables

  .label dst = 0
    // [19] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [19] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [20] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [21] return 
  rts
  // memset::@2
__b2:
  // [22] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [23] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [19] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [19] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label y = 2
  .label row = 3
    // asm { sei  }
  sei
  // [1] call memset
  // [18] phi from main to memset [phi:main->memset]
  jsr memset
  // [2] phi from main main::@1 to main::@1 [phi:main/main::@1->main::@1]
__b5:
  // [2] phi main::row#6 = DEFAULT_SCREEN [phi:main/main::@1->main::@1#0] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z row
  lda #>DEFAULT_SCREEN
  sta.z row+1
  // [2] phi main::y#2 = 0 [phi:main/main::@1->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // main::@1
__b1:
  // [3] if(main::y#2<8) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #8
  bcc __b2
  jmp __b5
  // main::@2
__b2:
  // [4] main::$2 = 1 << main::y#2 -- vbuaa=vbuc1_rol_vbuz1 
  lda #1
  ldy.z y
  cpy #0
  beq !e+
!:
  asl
  dey
  bne !-
!e:
  // [5] main::$3 = $ff ^ main::$2 -- vbuaa=vbuc1_bxor_vbuaa 
  eor #$ff
  // [6] *KEYBOARD_SCAN = main::$3 -- _deref_pbuc1=vbuaa 
  sta KEYBOARD_SCAN
  // [7] *KEYBOARD_INPUT = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta KEYBOARD_INPUT
  // [8] main::key_bit#0 = *KEYBOARD_INPUT ^ $ff -- vbuxx=_deref_pbuc1_bxor_vbuc2 
  lda #$ff
  eor KEYBOARD_INPUT
  tax
  // [9] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [9] phi main::key_bit#2 = main::key_bit#0 [phi:main::@2->main::@3#0] -- register_copy 
  // [9] phi main::x#2 = 0 [phi:main::@2->main::@3#1] -- vbuyy=vbuc1 
  ldy #0
  // main::@3
__b3:
  // [10] if(main::x#2<8) goto main::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #8
  bcc __b4
  // main::@5
  // [11] main::row#1 = main::row#6 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z row
  sta.z row
  bcc !+
  inc.z row+1
!:
  // [12] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [2] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [2] phi main::row#6 = main::row#1 [phi:main::@5->main::@1#0] -- register_copy 
  // [2] phi main::y#2 = main::y#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [13] main::$6 = main::key_bit#2 & $80 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$80
  // [14] if(0==main::$6) goto main::@6 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b6
  // main::@7
  // [15] main::row#6[main::x#2] = '*' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #'*'
  sta (row),y
  // main::@6
__b6:
  // [16] main::key_bit#1 = main::key_bit#2 << 1 -- vbuxx=vbuxx_rol_1 
  txa
  asl
  tax
  // [17] main::x#1 = ++ main::x#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [9] phi main::key_bit#2 = main::key_bit#1 [phi:main::@6->main::@3#0] -- register_copy 
  // [9] phi main::x#2 = main::x#1 [phi:main::@6->main::@3#1] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore

