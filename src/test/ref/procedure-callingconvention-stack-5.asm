  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Return value larger than parameter
  // Global constants and variables

    // constants
  .label SIZEOF_INT = 2
  .label STACK_BASE = $103
  .label SCREEN = $400

    // variables

  .label current = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__1 = 6
  .label main__0 = 4
    // sideeffect stackpushpadding(2) -- _stackpushpadding_2 
  pha
  pha
  // [10] callexecute next  -- call_vprc1 
  jsr next
  // [11] main::$0 = stackpull(int) -- vwsz1=_stackpullsword_ 
  pla
  sta.z main__0
  pla
  sta.z main__0+1
  // [12] *SCREEN = main::$0 -- _deref_pwsc1=vwsz1 
  lda.z main__0
  sta SCREEN
  lda.z main__0+1
  sta SCREEN+1
  // sideeffect stackpushpadding(2) -- _stackpushpadding_2 
  pha
  pha
  // [14] callexecute next  -- call_vprc1 
  jsr next
  // [15] main::$1 = stackpull(int) -- vwsz1=_stackpullsword_ 
  pla
  sta.z main__1
  pla
  sta.z main__1+1
  // [16] *(SCREEN+1*SIZEOF_INT) = main::$1 -- _deref_pwsc1=vwsz1 
  lda.z main__1
  sta SCREEN+1*SIZEOF_INT
  lda.z main__1+1
  sta SCREEN+1*SIZEOF_INT+1
  // main::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // next
// __zp(2) int next()
next: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

  .label return = 4
    // [5] next::return#0 = current -- vwsz1=vwsz2 
  lda.z current
  sta.z return
  lda.z current+1
  sta.z return+1
  // [6] current = ++ current -- vwsz1=_inc_vwsz1 
  inc.z current
  bne !+
  inc.z current+1
!:
  // next::@return
  // [7] stackidx(int,next::OFFSET_STACK_RETURN_0) = next::return#0 -- _stackidxsword_vbuc1=vwsz1 
  tsx
  lda.z return
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  lda.z return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_0+1,x
  // [8] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] current = $30 -- vwsz1=vwsc1 
  lda #<$30
  sta.z current
  lda #>$30
  sta.z current+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

