  // Commodore 64 PRG executable file
.file [name="linkedlist-kc.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
/// @file
/// A lightweight library for printing on the C64.
///
/// Printing with this library is done by calling print_ function for each element
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_NODE_VALUE = 2
  .label print_screen = $400

    // variables

  .label Ticks = 2
  .label Ticks_1 = 4
  .label free_ = 6
  .label last_time = 8
  .label print_char_cursor = $a
  .label print_line_cursor = $c
  .label root = $e
    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [63] phi from print_ln to print_ln::@1 [phi:print_ln->print_ln::@1]
  // [63] phi print_line_cursor#9 = print_screen#0 [phi:print_ln->print_ln::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [63] phi from print_ln::@1 to print_ln::@1 [phi:print_ln::@1->print_ln::@1]
  // [63] phi print_line_cursor#9 = print_line_cursor#0 [phi:print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [64] print_line_cursor#0 = print_line_cursor#9 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [65] if(print_line_cursor#0<print_char_cursor#28) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [66] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp($c) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = $12
    // [57] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [58] call print_uchar
  // [67] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [67] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [59] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [60] call print_uchar
  // [67] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [67] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [61] return 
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

    // [68] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [69] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [70] call print_char
// Table of hexadecimal digits
  // [40] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [40] phi print_char_cursor#27 = print_char_cursor#28 [phi:print_uchar->print_char#0] -- register_copy 
  // [40] phi print_char::ch#3 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [71] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [72] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [73] call print_char
  // [40] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [40] phi print_char_cursor#27 = print_char_cursor#28 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [40] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [74] return 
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

    // [41] *print_char_cursor#27 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [42] print_char_cursor#28 = ++ print_char_cursor#27 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [43] return 
  rts
}

    // code segment
.segment Code
  // start
// void start()
start: {

    // constants
  .label LAST_TIME = last_time

    // variables

    // asm { jsr$FFDE staLAST_TIME stxLAST_TIME+1  }
  jsr $ffde
  sta LAST_TIME
  stx LAST_TIME+1
  // start::@return
  // [25] return 
  rts
}

    // code segment
.segment Code
  // end
// void end()
end: {

    // constants

    // variables

    // [44] Ticks#0 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks
  lda.z last_time+1
  sta.z Ticks+1
  // [45] call start
  jsr start
  // end::@1
  // [46] last_time = last_time - Ticks#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z last_time
  sec
  sbc.z Ticks
  sta.z last_time
  lda.z last_time+1
  sbc.z Ticks+1
  sta.z last_time+1
  // [47] Ticks#1 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks_1
  lda.z last_time+1
  sta.z Ticks_1+1
  // [48] print_uint::w#0 = Ticks#1
  // [49] call print_uint
  jsr print_uint
  // [50] phi from end::@1 to end::@2 [phi:end::@1->end::@2]
  // end::@2
  // [51] call print_ln
  // [62] phi from end::@2 to print_ln [phi:end::@2->print_ln]
  jsr print_ln
  // end::@return
  // [52] return 
  rts
}

    // code segment
.segment Code
  // alloc
// __zp(4) struct node * alloc()
alloc: {

    // constants

    // variables

  .label alloc__1 = $10
  .label return = $10
    // [53] alloc::$1 = free_#24 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z free_
  asl
  sta.z alloc__1
  lda.z free_+1
  rol
  sta.z alloc__1+1
  asl.z alloc__1
  rol.z alloc__1+1
  // [54] alloc::return#0 = heap + alloc::$1 -- pssz1=pssc1_plus_vwuz1 
  lda.z return
  clc
  adc #<heap
  sta.z return
  lda.z return+1
  adc #>heap
  sta.z return+1
  // [55] free_#14 = ++ free_#24 -- vwuz1=_inc_vwuz1 
  inc.z free_
  bne !+
  inc.z free_+1
!:
  // alloc::@return
  // [56] return 
  rts
}

    // code segment
.segment Code
  // prepend
// void prepend(__zp($a) unsigned int x)
prepend: {

    // constants

    // variables

  .label new = $10
  .label x = $14
    // [27] call alloc
  jsr alloc
  // [28] alloc::return#2 = alloc::return#0
  // prepend::@1
  // [29] prepend::new#1 = alloc::return#2
  // [30] *((struct node **)prepend::new#1) = root#22 -- _deref_qssz1=pssz2 
  ldy #0
  lda.z root
  sta (new),y
  iny
  lda.z root+1
  sta (new),y
  // [31] ((unsigned int *)prepend::new#1)[OFFSET_STRUCT_NODE_VALUE] = prepend::x#0 -- pwuz1_derefidx_vbuc1=vwuz2 
  ldy #OFFSET_STRUCT_NODE_VALUE
  lda.z x
  sta (new),y
  iny
  lda.z x+1
  sta (new),y
  // [32] root#12 = prepend::new#1 -- pssz1=pssz2 
  lda.z new
  sta.z root
  lda.z new+1
  sta.z root+1
  // prepend::@return
  // [33] return 
  rts
}

    // code segment
.segment Code
  // sum
// __zp(6) unsigned int sum()
sum: {

    // constants

    // variables

  .label current = $16
  .label return = $18
  .label s = $18
    // [34] sum::current#1 = root#12
  // [35] phi from sum to sum::@1 [phi:sum->sum::@1]
  // [35] phi sum::s#3 = 0 [phi:sum->sum::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z s
  sta.z s+1
  // [35] phi sum::current#3 = sum::current#1 [phi:sum->sum::@1#1] -- register_copy 
  // sum::@1
__b1:
  // [36] if((struct node *)0!=sum::current#3) goto sum::@2 -- pssc1_neq_pssz1_then_la1 
  lda.z current+1
  cmp #>0
  bne __b2
  lda.z current
  cmp #<0
  bne __b2
  // sum::@return
  // [37] return 
  rts
  // sum::@2
__b2:
  // [38] sum::s#2 = sum::s#3 + ((unsigned int *)sum::current#3)[OFFSET_STRUCT_NODE_VALUE] -- vwuz1=vwuz1_plus_pwuz2_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_NODE_VALUE
  clc
  lda.z s
  adc (current),y
  sta.z s
  iny
  lda.z s+1
  adc (current),y
  sta.z s+1
  // [39] sum::current#2 = *((struct node **)sum::current#3) -- pssz1=_deref_qssz1 
  ldy #0
  lda (current),y
  pha
  iny
  lda (current),y
  sta.z current+1
  pla
  sta.z current
  // [35] phi from sum::@2 to sum::@1 [phi:sum::@2->sum::@1]
  // [35] phi sum::s#3 = sum::s#2 [phi:sum::@2->sum::@1#0] -- register_copy 
  // [35] phi sum::current#3 = sum::current#2 [phi:sum::@2->sum::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = $14
  .label main__5 = $18
    // [6] call start
  jsr start
  // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi main::c#7 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [7] phi print_char_cursor#48 = print_screen#0 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [7] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [7] phi main::c#7 = main::c#1 [phi:main::@7->main::@1#0] -- register_copy 
  // [7] phi print_char_cursor#48 = print_char_cursor#28 [phi:main::@7->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [8] phi root#22 = (struct node *)(void *) 0 [phi:main::@1->main::@2#0] -- pssz1=pssc1 
  lda #<0
  sta.z root
  sta.z root+1
  // [8] phi free_#24 = 0 [phi:main::@1->main::@2#1] -- vwuz1=vbuc1 
  sta.z free_
  sta.z free_+1
  // [8] phi main::i#2 = 0 [phi:main::@1->main::@2#2] -- vwuz1=vwuc1 
  sta.z i
  sta.z i+1
  // [8] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [8] phi root#22 = root#12 [phi:main::@5->main::@2#0] -- register_copy 
  // [8] phi free_#24 = free_#14 [phi:main::@5->main::@2#1] -- register_copy 
  // [8] phi main::i#2 = main::i#1 [phi:main::@5->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [9] prepend::x#0 = main::i#2
  // [10] call prepend
  // [26] phi from main::@2 to prepend [phi:main::@2->prepend]
  jsr prepend
  // main::@5
  // [11] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [12] if(main::i#1!=$bb8) goto main::@2 -- vwuz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>$bb8
  bne __b2
  lda.z i
  cmp #<$bb8
  bne __b2
  // [13] phi from main::@5 to main::@3 [phi:main::@5->main::@3]
  // main::@3
  // [14] call sum
  jsr sum
  // [15] sum::return#2 = sum::s#3
  // main::@6
  // [16] main::$5 = sum::return#2
  // [17] print_char::ch#2 = (char)main::$5 -- vbuaa=_byte_vwuz1 
  lda.z main__5
  // [18] call print_char
  // [40] phi from main::@6 to print_char [phi:main::@6->print_char]
  // [40] phi print_char_cursor#27 = print_char_cursor#48 [phi:main::@6->print_char#0] -- register_copy 
  // [40] phi print_char::ch#3 = print_char::ch#2 [phi:main::@6->print_char#1] -- register_copy 
  jsr print_char
  // main::@7
  // [19] main::c#1 = ++ main::c#7 -- vbuxx=_inc_vbuxx 
  inx
  // [20] if(main::c#1!=5) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #5
  bne __b1
  // [21] phi from main::@7 to main::@4 [phi:main::@7->main::@4]
  // main::@4
  // [22] call end
  jsr end
  // main::@return
  // [23] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] last_time = 0 -- vwuz1=vwuc1 
  lda #<0
  sta.z last_time
  sta.z last_time+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [5] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  heap: .fill 4*$fa0, 0

