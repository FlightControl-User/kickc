  // Commodore 64 PRG executable file
.file [name="number-type.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the number type used for constant expressions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call testBytes
  jsr testBytes
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call testSBytes
  jsr testSBytes
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // testBytes
// void testBytes()
testBytes: {

    // constants
  // Constant values resolvable to bytes
  .label SCREEN = $400

    // variables

    // [5] *testBytes::SCREEN = $c -- _deref_pbuc1=vbuc2 
  lda #$c
  sta SCREEN
  // [6] *(testBytes::SCREEN+1) = 6+6 -- _deref_pbuc1=vbuc2 
  lda #6+6
  sta SCREEN+1
  // [7] *(testBytes::SCREEN+2) = $12-6 -- _deref_pbuc1=vbuc2 
  lda #$12-6
  sta SCREEN+2
  // [8] *(testBytes::SCREEN+3) = (char)$714-$708 -- _deref_pbuc1=vbuc2 
  lda #$714-$708
  sta SCREEN+3
  // [9] *(testBytes::SCREEN+4) = 1+2+3+6 -- _deref_pbuc1=vbuc2 
  lda #1+2+3+6
  sta SCREEN+4
  // [10] *(testBytes::SCREEN+5) = 2*6 -- _deref_pbuc1=vbuc2 
  lda #2*6
  sta SCREEN+5
  // [11] *(testBytes::SCREEN+6) = 3<<2 -- _deref_pbuc1=vbuc2 
  lda #3<<2
  sta SCREEN+6
  // [12] *(testBytes::SCREEN+7) = $18>>1 -- _deref_pbuc1=vbuc2 
  lda #$18>>1
  sta SCREEN+7
  // [13] *(testBytes::SCREEN+8) = $f&$1c -- _deref_pbuc1=vbuc2 
  lda #$f&$1c
  sta SCREEN+8
  // [14] *(testBytes::SCREEN+9) = 4|8 -- _deref_pbuc1=vbuc2 
  lda #4|8
  sta SCREEN+9
  // [15] *(testBytes::SCREEN+$a) = 5^9 -- _deref_pbuc1=vbuc2 
  lda #5^9
  sta SCREEN+$a
  // [16] *(testBytes::SCREEN+$b) = 2+2*$f/5 -- _deref_pbuc1=vbuc2 
  lda #(2+2)*$f/5
  sta SCREEN+$b
  // [17] *(testBytes::SCREEN+$c) = (char)$1000+$c -- _deref_pbuc1=vbuc2 
  lda #$ff&$1000+$c
  sta SCREEN+$c
  // testBytes::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // testSBytes
// void testSBytes()
testSBytes: {

    // constants
  // Constant values resolvable to signed bytes
  .label SCREEN = $428

    // variables

    // [19] *testSBytes::SCREEN = -$c -- _deref_pbsc1=vbsc2 
  lda #-$c
  sta SCREEN
  // [20] *(testSBytes::SCREEN+1) = (signed char)-6-6 -- _deref_pbsc1=vbsc2 
  lda #-6-6
  sta SCREEN+1
  // [21] *(testSBytes::SCREEN+2) = (signed char)-$12+6 -- _deref_pbsc1=vbsc2 
  lda #-$12+6
  sta SCREEN+2
  // [22] *(testSBytes::SCREEN+3) = (signed char)-$714+$708 -- _deref_pbsc1=vbsc2 
  lda #-$714+$708
  sta SCREEN+3
  // [23] *(testSBytes::SCREEN+4) = (signed char)-1-2-3-6 -- _deref_pbsc1=vbsc2 
  lda #-1-2-3-6
  sta SCREEN+4
  // [24] *(testSBytes::SCREEN+5) = (signed char)-2*6 -- _deref_pbsc1=vbsc2 
  lda #-2*6
  sta SCREEN+5
  // [25] *(testSBytes::SCREEN+6) = -3<<2 -- _deref_pbsc1=vbsc2 
  lda #-3<<2
  sta SCREEN+6
  // [26] *(testSBytes::SCREEN+7) = -$18>>1 -- _deref_pbsc1=vbsc2 
  lda #-$18>>1
  sta SCREEN+7
  // [27] *(testSBytes::SCREEN+8) = -4&-9 -- _deref_pbsc1=vbsc2 
  lda #-4&-9
  sta SCREEN+8
  // [28] *(testSBytes::SCREEN+9) = (signed char)-$10|-$fc -- _deref_pbsc1=vbsc2 
  lda #-$10|-$fc
  sta SCREEN+9
  // [29] *(testSBytes::SCREEN+$a) = (signed char)-2-2*$f/5 -- _deref_pbsc1=vbsc2 
  lda #(-2-2)*$f/5
  sta SCREEN+$a
  // [30] *(testSBytes::SCREEN+$b) = (signed char)$1000-$c -- _deref_pbsc1=vbsc2 
  lda #$ff&$1000-$c
  sta SCREEN+$b
  // testSBytes::@return
  // [31] return 
  rts
}

    // File Data Internal or Ignore

