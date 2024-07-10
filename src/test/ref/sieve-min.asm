  // Commodore 64 PRG executable file
.file [name="sieve-min.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// C standard library string.h
///
/// Functions to manipulate C strings and arrays.
/// NULL pointer
  // Global constants and variables

    // constants
  .label COUNT = $4000
  /* Up to what number? */
  .label SQRT_COUNT = $80
  .label SCREEN = $400
  /* Sqrt of COUNT */
  .label sieve = $1000
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = 0
  .label str = sieve
  .label end = str+COUNT

    // variables

  .label dst = 4
    // [26] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [26] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [27] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [28] return 
  rts
  // memset::@2
__b2:
  // [29] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [30] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [26] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [26] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp($a) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = 6
    // [31] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [32] call print_uchar
  // [40] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [40] phi print_char_cursor#28 = print_char_cursor#29 [phi:print_uint->print_uchar#0] -- register_copy 
  // [40] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [33] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [34] call print_uchar
  // [40] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [40] phi print_char_cursor#28 = print_char_cursor#21 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [40] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [35] return 
  rts
}

    // code segment
.segment Code
  // print_uchar
// Print a char as HEX
// void print_uchar(__register(X) char b)
print_uchar: {

    // constants

    // variables

    // [41] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [42] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [43] call print_char
// Table of hexadecimal digits
  // [36] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [36] phi print_char_cursor#20 = print_char_cursor#28 [phi:print_uchar->print_char#0] -- register_copy 
  // [36] phi print_char::ch#3 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [44] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [45] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [46] call print_char
  // [36] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [36] phi print_char_cursor#20 = print_char_cursor#21 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [36] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [47] return 
  rts
}

    // code segment
.segment Code
  // print_char
// Print a single char
// void print_char(__register(A) char ch)
print_char: {

    // constants

    // variables

    // [37] *print_char_cursor#20 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [38] print_char_cursor#21 = ++ print_char_cursor#20 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [39] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 8
  .label i_1 = 6
  .label j = $a
  .label main__16 = 4
  .label s = $c
  .label sieve_i = $e
    // [1] call memset
// Fill sieve with zeros
  // [25] phi from main to memset [phi:main->memset]
  jsr memset
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::sieve_i#2 = sieve+2 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<sieve+2
  sta.z sieve_i
  lda #>sieve+2
  sta.z sieve_i+1
  // [2] phi main::i#12 = 2 [phi:main->main::@1#1] -- vwuz1=vwuc1 
  lda #<2
  sta.z i
  lda #>2
  sta.z i+1
  // main::@1
__b1:
  // [3] if(main::i#12<SQRT_COUNT) goto main::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #SQRT_COUNT
  bcc __b2
!:
  // [4] phi from main::@1 to main::@7 [phi:main::@1->main::@7]
  // [4] phi print_char_cursor#29 = print_screen#0 [phi:main::@1->main::@7#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [4] phi main::i#10 = 2 [phi:main::@1->main::@7#1] -- vwuz1=vbuc1 
  lda #<2
  sta.z i_1
  lda #>2
  sta.z i_1+1
  // main::@7
__b7:
  // [5] if(main::i#10<$4c7) goto main::@8 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i_1+1
  cmp #>$4c7
  bcc __b8
  bne !+
  lda.z i_1
  cmp #<$4c7
  bcc __b8
!:
  // main::@11
__b11:
  // [6] *(SCREEN+$3e7) = ++ *(SCREEN+$3e7) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$3e7
  jmp __b11
  // main::@8
__b8:
  // [7] main::$16 = sieve + main::i#10 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i_1
  clc
  adc #<sieve
  sta.z main__16
  lda.z i_1+1
  adc #>sieve
  sta.z main__16+1
  // [8] if(0!=*main::$16) goto main::@9 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (main__16),y
  cmp #0
  bne __b9
  // main::@10
  // [9] print_uint::w#0 = main::i#10
  // [10] call print_uint
  jsr print_uint
  // [11] phi from main::@10 to main::@12 [phi:main::@10->main::@12]
  // main::@12
  // [12] call print_char
  // [36] phi from main::@12 to print_char [phi:main::@12->print_char]
  // [36] phi print_char_cursor#20 = print_char_cursor#21 [phi:main::@12->print_char#0] -- register_copy 
  // [36] phi print_char::ch#3 = ' ' [phi:main::@12->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [13] phi from main::@12 main::@8 to main::@9 [phi:main::@12/main::@8->main::@9]
  // [13] phi print_char_cursor#35 = print_char_cursor#21 [phi:main::@12/main::@8->main::@9#0] -- register_copy 
  // main::@9
__b9:
  // [14] main::i#3 = ++ main::i#10 -- vwuz1=_inc_vwuz1 
  inc.z i_1
  bne !+
  inc.z i_1+1
!:
  // [4] phi from main::@9 to main::@7 [phi:main::@9->main::@7]
  // [4] phi print_char_cursor#29 = print_char_cursor#35 [phi:main::@9->main::@7#0] -- register_copy 
  // [4] phi main::i#10 = main::i#3 [phi:main::@9->main::@7#1] -- register_copy 
  jmp __b7
  // main::@2
__b2:
  // [15] if(0!=*main::sieve_i#2) goto main::@3 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (sieve_i),y
  cmp #0
  bne __b3
  // main::@6
  // [16] main::j#0 = main::i#12 << 1 -- vwuz1=vwuz2_rol_1 
  /* Prime number - mark all multiples */
  lda.z i
  asl
  sta.z j
  lda.z i+1
  rol
  sta.z j+1
  // [17] main::s#0 = sieve + main::j#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z j
  clc
  adc #<sieve
  sta.z s
  lda.z j+1
  adc #>sieve
  sta.z s+1
  // [18] phi from main::@5 main::@6 to main::@4 [phi:main::@5/main::@6->main::@4]
  // [18] phi main::s#2 = main::s#1 [phi:main::@5/main::@6->main::@4#0] -- register_copy 
  // [18] phi main::j#2 = main::j#1 [phi:main::@5/main::@6->main::@4#1] -- register_copy 
  // main::@4
__b4:
  // [19] if(main::j#2<COUNT) goto main::@5 -- vwuz1_lt_vwuc1_then_la1 
  lda.z j+1
  cmp #>COUNT
  bcc __b5
  bne !+
  lda.z j
  cmp #<COUNT
  bcc __b5
!:
  // main::@3
__b3:
  // [20] main::i#2 = ++ main::i#12 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [21] main::sieve_i#1 = ++ main::sieve_i#2 -- pbuz1=_inc_pbuz1 
  inc.z sieve_i
  bne !+
  inc.z sieve_i+1
!:
  // [2] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [2] phi main::sieve_i#2 = main::sieve_i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [2] phi main::i#12 = main::i#2 [phi:main::@3->main::@1#1] -- register_copy 
  jmp __b1
  // main::@5
__b5:
  // [22] *main::s#2 = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  ldy #0
  sta (s),y
  // [23] main::s#1 = main::s#2 + main::i#12 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z s
  adc.z i
  sta.z s
  lda.z s+1
  adc.z i+1
  sta.z s+1
  // [24] main::j#1 = main::j#2 + main::i#12 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z j
  adc.z i
  sta.z j
  lda.z j+1
  adc.z i+1
  sta.z j+1
  jmp __b4
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

