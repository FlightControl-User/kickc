  // Atari XL/XE executable XEX file with a single segment
// https://www.atarimax.com/jindroush.atari.org/afmtexe.html
.plugin "dk.camelot64.kickass.xexplugin.AtariXex"
.file [name="function-pointer-noarg-call-13.xex", type="bin", segments="XexFile"]
.segmentdef XexFile [segments="Program", modify="XexFormat", _RunAddr=main]
.segmentdef Program [segments="Code, Data"]
.segmentdef Code [start=$2000]
.segmentdef Data [startAfter="Code"]
    // File Comments
// Tests trouble passing a function pointer
// See https://gitlab.com/camelot/kickc/-/issues/557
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

    // [4] enableDLI::dliptr = (void *)&fn1 -- pvoz1=pvoc1 
  lda #<fn1
  sta.z enableDLI.dliptr
  lda #>fn1
  sta.z enableDLI.dliptr+1
  // [5] call enableDLI
  jsr enableDLI
  // main::@1
  // [6] enableDLI::dliptr = (void *)&fn2 -- pvoz1=pvoc1 
  lda #<fn2
  sta.z enableDLI.dliptr
  lda #>fn2
  sta.z enableDLI.dliptr+1
  // [7] call enableDLI
  jsr enableDLI
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants

    // variables

    // [2] *r = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta r
  // fn1::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // fn2
// void fn2()
fn2: {

    // constants

    // variables

    // [0] *r = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta r
  // fn2::@return
  // [1] return 
  rts
}

    // code segment
.segment Code
  // enableDLI
// void enableDLI(__zp($80) void * volatile dliptr)
enableDLI: {

    // constants

    // variables

  .label dliptr = $80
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
  // [10] return 
  rts
}

    // File Data Internal or Ignore

