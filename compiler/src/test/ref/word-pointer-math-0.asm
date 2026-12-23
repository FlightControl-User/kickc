  // Commodore 64 PRG executable file
.file [name="word-pointer-math-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple word pointer math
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
  .label SCREEN = $400+6*$28
  .label words = $400

    // variables

  .label w1 = 2
  .label w2 = 4
    // [0] main::w1#0 = *(main::words+1*SIZEOF_UNSIGNED_INT) -- vwuz1=_deref_pwuc1 
  lda words+1*SIZEOF_UNSIGNED_INT
  sta.z w1
  lda words+1*SIZEOF_UNSIGNED_INT+1
  sta.z w1+1
  // [1] main::$1 = byte0  main::w1#0 -- vbuaa=_byte0_vwuz1 
  lda.z w1
  // [2] *main::SCREEN = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [3] main::$2 = byte1  main::w1#0 -- vbuaa=_byte1_vwuz1 
  lda.z w1+1
  // [4] *(main::SCREEN+1) = main::$2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [5] main::w2#0 = *(main::words+2*SIZEOF_UNSIGNED_INT) -- vwuz1=_deref_pwuc1 
  lda words+2*SIZEOF_UNSIGNED_INT
  sta.z w2
  lda words+2*SIZEOF_UNSIGNED_INT+1
  sta.z w2+1
  // [6] main::$4 = byte0  main::w2#0 -- vbuaa=_byte0_vwuz1 
  lda.z w2
  // [7] *(main::SCREEN+2) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2
  // [8] main::$5 = byte1  main::w2#0 -- vbuaa=_byte1_vwuz1 
  lda.z w2+1
  // [9] *(main::SCREEN+3) = main::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+3
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

