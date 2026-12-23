  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Illustrates live range problem with function variable printother::i and global variable val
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

  .label i = 3
    // [22] phi from main to main::@1 [phi:main->main::@1]
  // [22] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [22] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [22] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [23] callexecute pval  -- call_vprc1 
  jsr pval
  // [24] callexecute printother  -- call_vprc1 
  jsr printother
  // [25] callexecute ival  -- call_vprc1 
  jsr ival
  // [26] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [27] if(main::i#1!=6) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #6
  cmp.z i
  bne __b1
  // main::@return
  // [28] return 
  rts
}

    // code segment
.segment Code
  // pval
// void pval()
pval: {

    // constants

    // variables

    // [19] callexecute printval  -- call_vprc1 
  jsr printval
  // pval::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // ival
// void ival()
ival: {

    // constants

    // variables

    // [16] callexecute incval  -- call_vprc1 
  jsr incval
  // ival::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // printval
// void printval()
printval: {

    // constants

    // variables

    // [13] *SCREEN = val -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN
  // printval::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // incval
// void incval()
incval: {

    // constants

    // variables

    // [11] val = ++ val -- vbuz1=_inc_vbuz1 
  inc.z val
  // incval::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // printother
// void printother()
printother: {

    // constants

    // variables

    // [6] phi from printother to printother::@1 [phi:printother->printother::@1]
  // [6] phi printother::i#2 = 0 [phi:printother->printother::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [6] phi from printother::@1 to printother::@1 [phi:printother::@1->printother::@1]
  // [6] phi printother::i#2 = printother::i#1 [phi:printother::@1->printother::@1#0] -- register_copy 
  // printother::@1
__b1:
  // [7] (SCREEN+$28)[printother::i#2] = ++ (SCREEN+$28)[printother::i#2] -- pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx 
  inc SCREEN+$28,x
  // [8] printother::i#1 = ++ printother::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(printother::i#1!=6) goto printother::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // printother::@return
  // [10] return 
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

