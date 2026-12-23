  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Illustrates live ranges for main::val and printline::i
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

  .label val = 2
    // [9] main::val#1 = *SCREEN -- vbuz1=_deref_pbuc1 
  lda SCREEN
  sta.z val
  // [10] callexecute printline  -- call_vprc1 
  jsr printline
  // [11] *(SCREEN+$50) = main::val#1 -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN+$50
  // main::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // printline
// void printline()
printline: {

    // constants

    // variables

    // [4] phi from printline to printline::@1 [phi:printline->printline::@1]
  // [4] phi printline::i#2 = 0 [phi:printline->printline::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // printline::@1
__b1:
  // [5] if(printline::i#2<$28) goto printline::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b2
  // printline::@return
  // [6] return 
  rts
  // printline::@2
__b2:
  // [7] SCREEN[printline::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta SCREEN,x
  // [8] printline::i#1 = ++ printline::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] phi from printline::@2 to printline::@1 [phi:printline::@2->printline::@1]
  // [4] phi printline::i#2 = printline::i#1 [phi:printline::@2->printline::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

