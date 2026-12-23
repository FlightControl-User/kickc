  // Commodore 64 PRG executable file
.file [name="word-pointer-compound.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test word pointer compound assignment
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$7 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [3] main::words[main::$7] = main::words[main::$7] + $101 -- pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_plus_vwuc2 
  tay
  lda words,y
  clc
  adc #<$101
  sta words,y
  lda words+1,y
  adc #>$101
  sta words+1,y
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@2
  // [6] main::$0 = byte1  *main::words -- vbuaa=_byte1__deref_pwuc1 
  lda words+1
  // [7] *main::SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [8] main::$1 = byte0  *main::words -- vbuaa=_byte0__deref_pwuc1 
  lda words
  // [9] *(main::SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [10] main::$2 = byte1  *(main::words+1*SIZEOF_UNSIGNED_INT) -- vbuaa=_byte1__deref_pwuc1 
  lda words+1*SIZEOF_UNSIGNED_INT+1
  // [11] *(main::SCREEN+2) = main::$2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2
  // [12] main::$3 = byte0  *(main::words+1*SIZEOF_UNSIGNED_INT) -- vbuaa=_byte0__deref_pwuc1 
  lda words+1*SIZEOF_UNSIGNED_INT
  // [13] *(main::SCREEN+3) = main::$3 -- _deref_pbuc1=vbuaa 
  sta SCREEN+3
  // [14] main::$4 = byte1  *(main::words+2*SIZEOF_UNSIGNED_INT) -- vbuaa=_byte1__deref_pwuc1 
  lda words+2*SIZEOF_UNSIGNED_INT+1
  // [15] *(main::SCREEN+4) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+4
  // [16] main::$5 = byte0  *(main::words+2*SIZEOF_UNSIGNED_INT) -- vbuaa=_byte0__deref_pwuc1 
  lda words+2*SIZEOF_UNSIGNED_INT
  // [17] *(main::SCREEN+5) = main::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+5
  // main::@return
  // [18] return 
  rts
.segment Data
  words: .word $3031, $3233, $3435
}

    // File Data Internal or Ignore

