  // Commodore 64 PRG executable file
.file [name="sinus-basic.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// A lightweight library for printing on the C64.
///
/// Printing with this library is done by calling print_ function for each element
  // Global constants and variables

    // constants
  // Zeropage addresses used to hold lo/hi-bytes of addresses of float numbers in MEM
  .label memLo = $fe
  .label memHi = $ff
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [78] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [78] phi print_line_cursor#7 = print_line_cursor#15 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [79] print_line_cursor#0 = print_line_cursor#7 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [80] if(print_line_cursor#0<print_char_cursor#25) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [81] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(6) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = 6
    // [72] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [73] call print_uchar
  // [82] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [82] phi print_char_cursor#33 = print_char_cursor#34 [phi:print_uint->print_uchar#0] -- register_copy 
  // [82] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [74] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [75] call print_uchar
  // [82] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [82] phi print_char_cursor#33 = print_char_cursor#25 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [82] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [76] return 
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

    // [83] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [84] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [85] call print_char
// Table of hexadecimal digits
  // [90] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [90] phi print_char_cursor#24 = print_char_cursor#33 [phi:print_uchar->print_char#0] -- register_copy 
  // [90] phi print_char::ch#2 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [86] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [87] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [88] call print_char
  // [90] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [90] phi print_char_cursor#24 = print_char_cursor#25 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [90] phi print_char::ch#2 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [89] return 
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

    // [91] *print_char_cursor#24 = print_char::ch#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [92] print_char_cursor#25 = ++ print_char_cursor#24 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [93] return 
  rts
}

    // code segment
.segment Code
  // setFAC
// FAC = unsigned int
// Set the FAC (floating point accumulator) to the integer value of a 16bit unsigned int
// void setFAC(__zp(6) unsigned int w)
setFAC: {

    // constants

    // variables

  .label prepareMEM1_mem = 6
  .label w = 6
    // setFAC::prepareMEM1
  // [35] setFAC::prepareMEM1_$0 = byte0  setFAC::prepareMEM1_mem#0 -- vbuaa=_byte0_vwuz1 
  lda.z prepareMEM1_mem
  // [36] *memLo = setFAC::prepareMEM1_$0 -- _deref_pbuc1=vbuaa 
  sta.z memLo
  // [37] setFAC::prepareMEM1_$1 = byte1  setFAC::prepareMEM1_mem#0 -- vbuaa=_byte1_vwuz1 
  lda.z prepareMEM1_mem+1
  // [38] *memHi = setFAC::prepareMEM1_$1 -- _deref_pbuc1=vbuaa 
  sta.z memHi
  // setFAC::@1
  // asm { ldymemLo ldamemHi jsr$b391  }
  // Load unsigned int register Y,A into FAC (floating point accumulator)
  ldy memLo
  jsr $b391
  // setFAC::@return
  // [40] return 
  rts
}

    // code segment
.segment Code
  // getFAC
// unsigned int = FAC
// Get the value of the FAC (floating point accumulator) as an integer 16bit unsigned int
// Destroys the value in the FAC in the process
// __zp(6) unsigned int getFAC()
getFAC: {

    // constants

    // variables

  .label return = 6
    // asm { jsr$b1aa stymemLo stamemHi  }
  // Load FAC (floating point accumulator) integer part into unsigned int register Y,A
  jsr $b1aa
  sty memLo
  sta memHi
  // [70] getFAC::return#0 = *memHi w= *memLo -- vwuz1=_deref_pbuc1_word__deref_pbuc2 
  sta.z return+1
  tya
  sta.z return
  // getFAC::@return
  // [71] return 
  rts
}

    // code segment
.segment Code
  // setMEMtoFAC
// MEM = FAC
// Stores the value of the FAC to memory
// Stores 5 chars (means it is necessary to allocate 5 chars to avoid clobbering other data using eg. char[] mem = {0, 0, 0, 0, 0};)
// void setMEMtoFAC(__zp(6) char *mem)
setMEMtoFAC: {

    // constants

    // variables

  .label mem = 6
    // setMEMtoFAC::prepareMEM1
  // [44] setMEMtoFAC::prepareMEM1_$0 = byte0  (unsigned int)setMEMtoFAC::mem#2 -- vbuaa=_byte0_vwuz1 
  lda.z mem
  // [45] *memLo = setMEMtoFAC::prepareMEM1_$0 -- _deref_pbuc1=vbuaa 
  sta.z memLo
  // [46] setMEMtoFAC::prepareMEM1_$1 = byte1  (unsigned int)setMEMtoFAC::mem#2 -- vbuaa=_byte1_vwuz1 
  lda.z mem+1
  // [47] *memHi = setMEMtoFAC::prepareMEM1_$1 -- _deref_pbuc1=vbuaa 
  sta.z memHi
  // setMEMtoFAC::@1
  // asm { ldxmemLo ldymemHi jsr$bbd4  }
  ldx memLo
  tay
  jsr $bbd4
  // setMEMtoFAC::@return
  // [49] return 
  rts
}

    // code segment
.segment Code
  // addMEMtoFAC
// FAC = MEM+FAC
// Set FAC to MEM (float saved in memory) plus FAC (float accumulator)
// Reads 5 chars from memory
// void addMEMtoFAC(char *mem)
addMEMtoFAC: {

    // constants
  .const prepareMEM1_mem = main.f_127

    // variables

    // addMEMtoFAC::prepareMEM1
  // [65] *memLo = byte0 addMEMtoFAC::prepareMEM1_mem#0 -- _deref_pbuc1=vbuc2 
  lda #<prepareMEM1_mem
  sta.z memLo
  // [66] *memHi = byte1 addMEMtoFAC::prepareMEM1_mem#0 -- _deref_pbuc1=vbuc2 
  lda #>prepareMEM1_mem
  sta.z memHi
  // addMEMtoFAC::@1
  // asm { ldamemLo ldymemHi jsr$b867  }
  lda memLo
  ldy memHi
  jsr $b867
  // addMEMtoFAC::@return
  // [68] return 
  rts
}

    // code segment
.segment Code
  // divMEMbyFAC
// FAC = MEM/FAC
// Set FAC to MEM (float saved in memory) divided by FAC (float accumulator)
// Reads 5 chars from memory
// void divMEMbyFAC(char *mem)
divMEMbyFAC: {

    // constants
  .const prepareMEM1_mem = main.f_i

    // variables

    // divMEMbyFAC::prepareMEM1
  // [58] *memLo = byte0 divMEMbyFAC::prepareMEM1_mem#0 -- _deref_pbuc1=vbuc2 
  lda #<prepareMEM1_mem
  sta.z memLo
  // [59] *memHi = byte1 divMEMbyFAC::prepareMEM1_mem#0 -- _deref_pbuc1=vbuc2 
  lda #>prepareMEM1_mem
  sta.z memHi
  // divMEMbyFAC::@1
  // asm { ldamemLo ldymemHi jsr$bb0f  }
  lda memLo
  ldy memHi
  jsr $bb0f
  // divMEMbyFAC::@return
  // [61] return 
  rts
}

    // code segment
.segment Code
  // mulFACbyMEM
// FAC = MEM*FAC
// Set FAC to MEM (float saved in memory) multiplied by FAC (float accumulator)
// Reads 5 chars from memory
// void mulFACbyMEM(__zp(6) char *mem)
mulFACbyMEM: {

    // constants

    // variables

  .label mem = 6
    // mulFACbyMEM::prepareMEM1
  // [51] mulFACbyMEM::prepareMEM1_$0 = byte0  (unsigned int)mulFACbyMEM::mem#2 -- vbuaa=_byte0_vwuz1 
  lda.z mem
  // [52] *memLo = mulFACbyMEM::prepareMEM1_$0 -- _deref_pbuc1=vbuaa 
  sta.z memLo
  // [53] mulFACbyMEM::prepareMEM1_$1 = byte1  (unsigned int)mulFACbyMEM::mem#2 -- vbuaa=_byte1_vwuz1 
  lda.z mem+1
  // [54] *memHi = mulFACbyMEM::prepareMEM1_$1 -- _deref_pbuc1=vbuaa 
  sta.z memHi
  // mulFACbyMEM::@1
  // asm { ldamemLo ldymemHi jsr$ba28  }
  lda memLo
  ldy memHi
  jsr $ba28
  // mulFACbyMEM::@return
  // [56] return 
  rts
}

    // code segment
.segment Code
  // sinFAC
// FAC = sin(FAC)
// Set FAC to sine of the FAC - sin(FAC)
// Sine is calculated on radians (0-2*PI)
// void sinFAC()
sinFAC: {

    // constants

    // variables

    // asm { jsr$e26b  }
  jsr $e26b
  // sinFAC::@return
  // [63] return 
  rts
}

    // code segment
.segment Code
  // divFACby10
// FAC = FAC/10
// Set FAC to FAC divided by 10
// void divFACby10()
divFACby10: {

    // constants

    // variables

    // asm { jsr$bafe  }
  jsr $bafe
  // divFACby10::@return
  // [42] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label f_2pi = $e2e5

    // variables

  .label i = 8
    // [1] call setFAC
  // [34] phi from main to setFAC [phi:main->setFAC]
  // [34] phi setFAC::prepareMEM1_mem#0 = $4fb [phi:main->setFAC#0] -- vwuz1=vwuc1 
  lda #<$4fb
  sta.z setFAC.prepareMEM1_mem
  lda #>$4fb
  sta.z setFAC.prepareMEM1_mem+1
  jsr setFAC
  // [2] phi from main to main::@2 [phi:main->main::@2]
  // main::@2
  // [3] call divFACby10
  jsr divFACby10
  // [4] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [5] call setMEMtoFAC
  // [43] phi from main::@3 to setMEMtoFAC [phi:main::@3->setMEMtoFAC]
  // [43] phi setMEMtoFAC::mem#2 = main::f_127 [phi:main::@3->setMEMtoFAC#0] -- pbuz1=pbuc1 
  lda #<f_127
  sta.z setMEMtoFAC.mem
  lda #>f_127
  sta.z setMEMtoFAC.mem+1
  jsr setMEMtoFAC
  // [6] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [6] phi print_line_cursor#15 = print_screen#0 [phi:main::@3->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [6] phi print_char_cursor#34 = print_screen#0 [phi:main::@3->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [6] phi main::i#10 = 1 [phi:main::@3->main::@1#2] -- vbuz1=vbuc1 
  lda #1
  sta.z i
  // main::@1
__b1:
  // [7] setFAC::w#1 = (unsigned int)main::i#10 -- vwuz1=_word_vbuz2 
  lda.z i
  sta.z setFAC.w
  lda #0
  sta.z setFAC.w+1
  // [8] call setFAC
  // [34] phi from main::@1 to setFAC [phi:main::@1->setFAC]
  // [34] phi setFAC::prepareMEM1_mem#0 = setFAC::w#1 [phi:main::@1->setFAC#0] -- register_copy 
  jsr setFAC
  // [9] phi from main::@1 to main::@4 [phi:main::@1->main::@4]
  // main::@4
  // [10] call mulFACbyMEM
  // [50] phi from main::@4 to mulFACbyMEM [phi:main::@4->mulFACbyMEM]
  // [50] phi mulFACbyMEM::mem#2 = main::f_2pi [phi:main::@4->mulFACbyMEM#0] -- pbuz1=pbuc1 
  lda #<f_2pi
  sta.z mulFACbyMEM.mem
  lda #>f_2pi
  sta.z mulFACbyMEM.mem+1
  jsr mulFACbyMEM
  // [11] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [12] call setMEMtoFAC
  // [43] phi from main::@5 to setMEMtoFAC [phi:main::@5->setMEMtoFAC]
  // [43] phi setMEMtoFAC::mem#2 = main::f_i [phi:main::@5->setMEMtoFAC#0] -- pbuz1=pbuc1 
  lda #<f_i
  sta.z setMEMtoFAC.mem
  lda #>f_i
  sta.z setMEMtoFAC.mem+1
  jsr setMEMtoFAC
  // [13] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [14] call setFAC
  // [34] phi from main::@6 to setFAC [phi:main::@6->setFAC]
  // [34] phi setFAC::prepareMEM1_mem#0 = $19 [phi:main::@6->setFAC#0] -- vwuz1=vbuc1 
  lda #<$19
  sta.z setFAC.prepareMEM1_mem
  lda #>$19
  sta.z setFAC.prepareMEM1_mem+1
  jsr setFAC
  // [15] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [16] call divMEMbyFAC
  // [57] phi from main::@7 to divMEMbyFAC [phi:main::@7->divMEMbyFAC]
  jsr divMEMbyFAC
  // [17] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [18] call sinFAC
  jsr sinFAC
  // [19] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [20] call mulFACbyMEM
  // [50] phi from main::@9 to mulFACbyMEM [phi:main::@9->mulFACbyMEM]
  // [50] phi mulFACbyMEM::mem#2 = main::f_127 [phi:main::@9->mulFACbyMEM#0] -- pbuz1=pbuc1 
  lda #<f_127
  sta.z mulFACbyMEM.mem
  lda #>f_127
  sta.z mulFACbyMEM.mem+1
  jsr mulFACbyMEM
  // [21] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [22] call addMEMtoFAC
  // [64] phi from main::@10 to addMEMtoFAC [phi:main::@10->addMEMtoFAC]
  jsr addMEMtoFAC
  // [23] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [24] call getFAC
  jsr getFAC
  // [25] getFAC::return#2 = getFAC::return#0
  // main::@12
  // [26] print_uint::w#0 = getFAC::return#2
  // [27] call print_uint
  jsr print_uint
  // [28] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [29] call print_ln
  // [77] phi from main::@13 to print_ln [phi:main::@13->print_ln]
  jsr print_ln
  // main::@14
  // [30] main::i#1 = ++ main::i#10 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [31] if(main::i#1!=$1a) goto main::@15 -- vbuz1_neq_vbuc1_then_la1 
  lda #$1a
  cmp.z i
  bne __b15
  // main::@return
  // [32] return 
  rts
  // main::@15
__b15:
  // [33] print_char_cursor#53 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [6] phi from main::@15 to main::@1 [phi:main::@15->main::@1]
  // [6] phi print_line_cursor#15 = print_line_cursor#0 [phi:main::@15->main::@1#0] -- register_copy 
  // [6] phi print_char_cursor#34 = print_char_cursor#53 [phi:main::@15->main::@1#1] -- register_copy 
  // [6] phi main::i#10 = main::i#1 [phi:main::@15->main::@1#2] -- register_copy 
  jmp __b1
.segment Data
  f_i: .byte 0, 0, 0, 0, 0
.segment Data
  f_127: .byte 0, 0, 0, 0, 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

