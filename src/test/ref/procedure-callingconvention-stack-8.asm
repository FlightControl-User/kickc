  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Illustrates live ranges for printline::i and global variable val
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label val = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [11] val = '-' -- vbuz1=vbuc1 
  lda #'-'
  sta.z val
  // [12] callexecute printline  -- call_vprc1 
  jsr printline
  // [13] *(SCREEN+$50) = val -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN+$50
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // printline
// void printline()
printline: {

    // constants

    // variables

    // [6] phi from printline to printline::@1 [phi:printline->printline::@1]
  // [6] phi printline::i#2 = 0 [phi:printline->printline::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // printline::@1
__b1:
  // [7] if(printline::i#2<$28) goto printline::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b2
  // printline::@return
  // [8] return 
  rts
  // printline::@2
__b2:
  // [9] SCREEN[printline::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta SCREEN,x
  // [10] printline::i#1 = ++ printline::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] phi from printline::@2 to printline::@1 [phi:printline::@2->printline::@1]
  // [6] phi printline::i#2 = printline::i#1 [phi:printline::@2->printline::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] val = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z val
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

