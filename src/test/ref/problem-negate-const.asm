  // Commodore 64 PRG executable file
.file [name="problem-negate-const.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(printneg)
    // File Comments
// Illustrates problem with negating a constant negative number
// KickAsm requires parenthesis for double negation to work
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // printneg
// void printneg(signed char c)
printneg: {

    // constants

    // variables

    // [0] *SCREEN = --4 -- _deref_pbsc1=vbsc2 
  lda #-(-4)
  sta SCREEN
  // printneg::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

