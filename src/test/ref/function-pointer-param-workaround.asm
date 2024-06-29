  // Commodore 64 PRG executable file
.file [name="function-pointer-param-workaround.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Demonstrates work-around for passing parameters to function pointers
// Save the return address, declare parameter variables
// Restore the return address
// Declare and pull a char parameter
// Begin passing parameters using the stack. Declares parameter variables.
// Pass a char parameter
  // Global constants and variables

    // constants
  .label SCREEN1 = $400
  .label SCREEN2 = $428

    // variables

  .label idx1 = 2
  .label idx2 = 3
    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants

    // variables

  .label param_char = $a
  .label ret_addr = $d
    // [19] fn1::ret_addr = 0 -- vwuz1=vwuc1 
  lda #<0
  sta.z ret_addr
  sta.z ret_addr+1
  // [20] fn1::param_char = 0 -- vbuz1=vbuc1 
  sta.z param_char
  // asm { pla staret_addr pla staret_addr+1  }
  pla
  sta ret_addr
  pla
  sta ret_addr+1
  // asm { pla staparam_char  }
  pla
  sta param_char
  // [23] fn1::b#0 = fn1::param_char -- vbuyy=vbuz1 
  tay
  // asm { pla staparam_char  }
  pla
  sta param_char
  // [25] fn1::c#0 = fn1::param_char -- vbuxx=vbuz1 
  tax
  // asm { ldaret_addr+1 pha ldaret_addr pha  }
  lda ret_addr+1
  pha
  lda ret_addr
  pha
  // [27] SCREEN1[idx1] = fn1::b#0 -- pbuc1_derefidx_vbuz1=vbuyy 
  // Function body
  tya
  ldy.z idx1
  sta SCREEN1,y
  // [28] idx1 = ++ idx1 -- vbuz1=_inc_vbuz1 
  inc.z idx1
  // [29] SCREEN1[idx1] = fn1::c#0 -- pbuc1_derefidx_vbuz1=vbuxx 
  ldy.z idx1
  txa
  sta SCREEN1,y
  // [30] idx1 = ++ idx1 -- vbuz1=_inc_vbuz1 
  inc.z idx1
  // fn1::@return
  // [31] return 
  rts
}

    // code segment
.segment Code
  // fn2
// void fn2()
fn2: {

    // constants

    // variables

  .label param_char = 9
  .label ret_addr = $b
    // [6] fn2::ret_addr = 0 -- vwuz1=vwuc1 
  lda #<0
  sta.z ret_addr
  sta.z ret_addr+1
  // [7] fn2::param_char = 0 -- vbuz1=vbuc1 
  sta.z param_char
  // asm { pla staret_addr pla staret_addr+1  }
  pla
  sta ret_addr
  pla
  sta ret_addr+1
  // asm { pla staparam_char  }
  pla
  sta param_char
  // [10] fn2::b#0 = fn2::param_char -- vbuyy=vbuz1 
  tay
  // asm { pla staparam_char  }
  pla
  sta param_char
  // [12] fn2::c#0 = fn2::param_char -- vbuxx=vbuz1 
  tax
  // asm { ldaret_addr+1 pha ldaret_addr pha  }
  lda ret_addr+1
  pha
  lda ret_addr
  pha
  // [14] SCREEN2[idx2] = fn2::b#0 -- pbuc1_derefidx_vbuz1=vbuyy 
  // Function body
  tya
  ldy.z idx2
  sta SCREEN2,y
  // [15] idx2 = ++ idx2 -- vbuz1=_inc_vbuz1 
  inc.z idx2
  // [16] SCREEN2[idx2] = fn2::c#0 -- pbuc1_derefidx_vbuz1=vbuxx 
  ldy.z idx2
  txa
  sta SCREEN2,y
  // [17] idx2 = ++ idx2 -- vbuz1=_inc_vbuz1 
  inc.z idx2
  // fn2::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label f = 4
  .label i = 6
  .label j = 7
  .label param_char = 8
    // [33] phi from main to main::@1 [phi:main->main::@1]
  // [33] phi main::i#2 = 'a' [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #'a'
  sta.z i
  // main::@1
__b1:
  // [34] if(main::i#2<='p') goto main::@2 -- vbuz1_le_vbuc1_then_la1 
  lda #'p'
  cmp.z i
  bcs __b4
  // main::@return
  // [35] return 
  rts
  // [36] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [36] phi main::j#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // main::@2
__b2:
  // [37] if(main::j#2<2) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z j
  cmp #2
  bcc __b3
  // main::@4
  // [38] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [33] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [33] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [39] main::param_char = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z param_char
  // [40] main::param_char = main::i#2 -- vbuz1=vbuz2 
  lda.z i
  sta.z param_char
  // asm { ldaparam_char pha  }
  pha
  // [42] main::param_char = main::j#2 -- vbuz1=vbuz2 
  lda.z j
  sta.z param_char
  // asm { ldaparam_char pha  }
  pha
  // [44] main::$3 = main::j#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z j
  asl
  // [45] main::f#0 = main::fns[main::$3] -- pprz1=qprc1_derefidx_vbuaa 
  tay
  lda fns,y
  sta.z f
  lda fns+1,y
  sta.z f+1
  // [46] callexecute *main::f#0  -- call__deref_pprz1 
  jsr icall1
  // main::@5
  // [47] main::j#1 = ++ main::j#2 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [36] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [36] phi main::j#2 = main::j#1 [phi:main::@5->main::@2#0] -- register_copy 
  jmp __b2
icall1:
  jmp (f)
.segment Data
  fns: .word fn1, fn2
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] idx1 = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx1
  // [2] idx2 = 0 -- vbuz1=vbuc1 
  sta.z idx2
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  // [32] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

