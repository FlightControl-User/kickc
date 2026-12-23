  // Commodore 64 PRG executable file
.file [name="function-pointer-problem-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// The following casuses an exception in pass 2
// https://gitlab.com/camelot/kickc/-/issues/561
  // Global constants and variables

    // constants
  .label r = $8000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [2] enableDLI::dliptr = (void *)&fn1 -- pvoz1=pvoc1 
  lda #<fn1
  sta.z enableDLI.dliptr
  lda #>fn1
  sta.z enableDLI.dliptr+1
  // [3] call enableDLI
  jsr enableDLI
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants

    // variables

    // [0] *r = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta r
  // fn1::@return
  // [1] return 
  rts
}

    // code segment
.segment Code
  // enableDLI
// void enableDLI(__zp(2) void * volatile dliptr)
enableDLI: {

    // constants

    // variables

  .label dliptr = 2
    // asm { ldadliptr stadlivec ldadliptr+1 stadlivec+1 jmp!+ dlivec: .byte0,0 !:  }
  lda dliptr
  sta dlivec
  lda dliptr+1
  sta dlivec+1
  jmp !+
dlivec:
  .byte 0, 0
!:
  // enableDLI::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

