  .cpu _huc6280// Commodore 64 PRG executable file
.file [name="cpu-huc6280.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the HUC6280 instructions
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

    // asm { sxy st0#$55 st1#$aa sax st2#$be say tma#2 bsr!+ tam#4 csl cla clx cly csh set tst#1+2,$3+4 tst#1+2*3,$7654/2 tst#1+2,$3+4,x tst#1+2*3,$7654/2,x !: rts  }
  sxy
  st0 #$55
  st1 #$aa
  sax
  st2 #$be
  say
  tma #2
  bsr !+
  tam #4
  csl
  cla
  clx
  cly
  csh
  set
  tst.z #1+2,3+4
  tst #1+2*3,$7654/2
  tst.z #1+2,3+4,x
  tst #1+2*3,$7654/2,x
!:
  rts
  // main::@return
  // [1] return 
}

    // File Data Internal or Ignore

