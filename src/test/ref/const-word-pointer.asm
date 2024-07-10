  // Commodore 64 PRG executable file
.file [name="const-word-pointer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a constant word pointers (pointing to a word placed on zeropage).
// The result when running is "CML!" on the screen.
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400
  .label wp = w

    // variables

  .label w = 2
    // [0] main::w = $d03 -- vwuz1=vwuc1 
  lda #<$d03
  sta.z w
  lda #>$d03
  sta.z w+1
  // [1] main::$0 = byte0  *main::wp -- vbuaa=_byte0__deref_pwuc1 
  lda.z wp
  // [2] *main::screen = main::$0 -- _deref_pbuc1=vbuaa 
  sta screen
  // [3] main::$1 = byte1  *main::wp -- vbuaa=_byte1__deref_pwuc1 
  lda.z wp+1
  // [4] *(main::screen+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta screen+1
  // [5] *main::wp = $210c -- _deref_pwuc1=vwuc2 
  lda #<$210c
  sta.z wp
  lda #>$210c
  sta.z wp+1
  // [6] main::$2 = byte0  *main::wp -- vbuaa=_byte0__deref_pwuc1 
  lda.z wp
  // [7] *(main::screen+2) = main::$2 -- _deref_pbuc1=vbuaa 
  sta screen+2
  // [8] main::$3 = byte1  *main::wp -- vbuaa=_byte1__deref_pwuc1 
  lda.z wp+1
  // [9] *(main::screen+3) = main::$3 -- _deref_pbuc1=vbuaa 
  sta screen+3
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

