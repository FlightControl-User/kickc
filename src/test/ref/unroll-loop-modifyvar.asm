  // Commodore 64 PRG executable file
.file [name="unroll-loop-modifyvar.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// An unrolled loop modifying a var used later
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // main::@1
  // [1] *(main::SCREEN+3) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta SCREEN+3
  // main::@1_1
  // [2] *(main::SCREEN+4) = 4 -- _deref_pbuc1=vbuc2 
  lda #4
  sta SCREEN+4
  // main::@1_2
  // [3] *(main::SCREEN+5) = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta SCREEN+5
  // main::@1_3
  // [4] *(main::SCREEN+6) = 6 -- _deref_pbuc1=vbuc2 
  lda #6
  sta SCREEN+6
  // main::@1_4
  // [5] *(main::SCREEN+7) = 7 -- _deref_pbuc1=vbuc2 
  lda #7
  sta SCREEN+7
  // main::@1_5
  // [6] *(main::SCREEN+8) = 8 -- _deref_pbuc1=vbuc2 
  lda #8
  sta SCREEN+8
  // main::@1_6
  // [7] *(main::SCREEN+9) = 9 -- _deref_pbuc1=vbuc2 
  lda #9
  sta SCREEN+9
  // main::@1_7
  // [8] *(main::SCREEN+$a) = $a -- _deref_pbuc1=vbuc2 
  lda #$a
  sta SCREEN+$a
  // main::@1_8
  // [9] *(main::SCREEN+$b) = $b -- _deref_pbuc1=vbuc2 
  lda #$b
  sta SCREEN+$b
  // main::@1_9
  // [10] *(main::SCREEN+$c) = $c -- _deref_pbuc1=vbuc2 
  lda #$c
  sta SCREEN+$c
  // main::@1_10
  // [11] *(main::SCREEN+$d) = $d -- _deref_pbuc1=vbuc2 
  lda #$d
  sta SCREEN+$d
  // main::@2
  // [12] *(main::SCREEN+$e) = $e -- _deref_pbuc1=vbuc2 
  lda #$e
  sta SCREEN+$e
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

