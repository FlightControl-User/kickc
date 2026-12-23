  // Commodore 64 PRG executable file
.file [name="varcall-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Parameter passing
  // Global constants and variables

    // constants
  .label BGCOL = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [2] setbg::col = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z setbg.col
  // [3] callexecute setbg  -- call_vprc1 
  jsr setbg
  // [4] setbg::col = $b -- vbuz1=vbuc1 
  lda #$b
  sta.z setbg.col
  // [5] callexecute setbg  -- call_vprc1 
  jsr setbg
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // setbg
// void setbg(__zp(2) char col)
setbg: {

    // constants

    // variables

  .label col = 2
    // [0] *BGCOL = setbg::col -- _deref_pbuc1=vbuz1 
  lda.z col
  sta BGCOL
  // setbg::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

