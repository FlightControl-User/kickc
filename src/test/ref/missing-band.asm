  // Commodore 64 PRG executable file
.file [name="missing-band.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates missing fragment
// https://gitlab.com/camelot/kickc/-/issues/293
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

  .label a = 2
    // [1] call foo
  jsr foo
  // [2] foo::return#0 = foo::return#1
  // main::@1
  // [3] main::$0 = foo::return#0
  // [4] main::a#1 = main::$0 & 3 -- vwuz1=vbuaa_band_vbuc1 
  and #3
  sta.z a
  lda #0
  sta.z a+1
  // [5] *SCREEN = (char)main::a#1 -- _deref_pbuc1=_byte_vwuz1 
  lda.z a
  sta SCREEN
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // foo
// __register(A) char foo(char x)
foo: {

    // constants
  .const x = 1

    // variables

    // [7] foo::return#1 = *(bar+foo::x#0) -- vbuaa=_deref_pbuc1 
  lda bar+x
  // foo::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  bar: .byte 9, 1, 2, 3, 4, 5, 6, 7, 8, 9

