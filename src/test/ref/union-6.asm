  // Commodore 64 PRG executable file
.file [name="union-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - union initializer with first element smaller than second
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((unsigned int *)&data) = $1234 -- _deref_pwuc1=vwuc2 
  lda #<$1234
  sta data
  lda #>$1234
  sta data+1
  // [1] main::$0 = byte1  *((unsigned int *)&data) -- vbuaa=_byte1__deref_pwuc1 
  // [2] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [3] main::$1 = byte0  *((unsigned int *)&data) -- vbuaa=_byte0__deref_pwuc1 
  lda data
  // [4] *(SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  data: .byte $c
  .fill 1, 0

