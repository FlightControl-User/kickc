  // Commodore 64 PRG executable file
.file [name="ptrtest.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test all types of pointers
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

    // [1] call lvalue
  jsr lvalue
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call rvalue
  jsr rvalue
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call rvaluevar
  // [23] phi from main::@2 to rvaluevar [phi:main::@2->rvaluevar]
  jsr rvaluevar
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call lvaluevar
  // [31] phi from main::@3 to lvaluevar [phi:main::@3->lvaluevar]
  jsr lvaluevar
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // lvalue
// void lvalue()
lvalue: {

    // constants
  // A constant pointer
  .label SCREEN = $400

    // variables

    // [9] *lvalue::SCREEN = 1 -- _deref_pbuc1=vbuc2 
  // LValue constant pointer dereference
  lda #1
  sta SCREEN
  // [10] *(lvalue::SCREEN+1) = 2 -- _deref_pbuc1=vbuc2 
  // LValue constant array constant indexing
  lda #2
  sta SCREEN+1
  // [11] phi from lvalue to lvalue::@1 [phi:lvalue->lvalue::@1]
  // [11] phi lvalue::i#2 = 2 [phi:lvalue->lvalue::@1#0] -- vbuxx=vbuc1 
  tax
  // lvalue::@1
__b1:
  // [12] if(lvalue::i#2<$a) goto lvalue::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // lvalue::@return
  // [13] return 
  rts
  // lvalue::@2
__b2:
  // [14] lvalue::SCREEN[lvalue::i#2] = 3 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #3
  sta SCREEN,x
  // [15] lvalue::i#1 = ++ lvalue::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] phi from lvalue::@2 to lvalue::@1 [phi:lvalue::@2->lvalue::@1]
  // [11] phi lvalue::i#2 = lvalue::i#1 [phi:lvalue::@2->lvalue::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // rvalue
// void rvalue()
rvalue: {

    // constants
  // A constant pointer
  .label SCREEN = $400
  .label screen2 = $400

    // variables

    // [16] rvalue::b#1 = *(rvalue::SCREEN+1) -- vbuaa=_deref_pbuc1 
  // RValue constant array pointer constant index
  lda SCREEN+1
  // [17] phi from rvalue to rvalue::@1 [phi:rvalue->rvalue::@1]
  // [17] phi rvalue::b#3 = rvalue::b#1 [phi:rvalue->rvalue::@1#0] -- register_copy 
  // [17] phi rvalue::i#2 = 2 [phi:rvalue->rvalue::@1#1] -- vbuxx=vbuc1 
  ldx #2
  // rvalue::@1
__b1:
  // [18] if(rvalue::i#2<$a) goto rvalue::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // rvalue::@3
  // [19] *rvalue::screen2 = rvalue::b#3 -- _deref_pbuc1=vbuaa 
  sta screen2
  // rvalue::@return
  // [20] return 
  rts
  // rvalue::@2
__b2:
  // [21] rvalue::b#2 = rvalue::SCREEN[rvalue::i#2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda SCREEN,x
  // [22] rvalue::i#1 = ++ rvalue::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [17] phi from rvalue::@2 to rvalue::@1 [phi:rvalue::@2->rvalue::@1]
  // [17] phi rvalue::b#3 = rvalue::b#2 [phi:rvalue::@2->rvalue::@1#0] -- register_copy 
  // [17] phi rvalue::i#2 = rvalue::i#1 [phi:rvalue::@2->rvalue::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // lvaluevar
// void lvaluevar()
lvaluevar: {

    // constants
  // LValue Variable pointer dereference
  .const b = 4

    // variables

  .label screen = 2
    // [32] phi from lvaluevar to lvaluevar::@1 [phi:lvaluevar->lvaluevar::@1]
  // [32] phi lvaluevar::screen#2 = (char *) 1024 [phi:lvaluevar->lvaluevar::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [32] phi lvaluevar::i#2 = 2 [phi:lvaluevar->lvaluevar::@1#1] -- vbuxx=vbuc1 
  ldx #2
  // lvaluevar::@1
__b1:
  // [33] if(lvaluevar::i#2<$a) goto lvaluevar::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // lvaluevar::@return
  // [34] return 
  rts
  // lvaluevar::@2
__b2:
  // [35] *lvaluevar::screen#2 = lvaluevar::b -- _deref_pbuz1=vbuc1 
  lda #b
  ldy #0
  sta (screen),y
  // [36] lvaluevar::screen#1 = ++ lvaluevar::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [37] lvaluevar::i#1 = ++ lvaluevar::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [32] phi from lvaluevar::@2 to lvaluevar::@1 [phi:lvaluevar::@2->lvaluevar::@1]
  // [32] phi lvaluevar::screen#2 = lvaluevar::screen#1 [phi:lvaluevar::@2->lvaluevar::@1#0] -- register_copy 
  // [32] phi lvaluevar::i#2 = lvaluevar::i#1 [phi:lvaluevar::@2->lvaluevar::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // rvaluevar
// void rvaluevar()
rvaluevar: {

    // constants
  .label screen2 = $400

    // variables

  .label screen = 2
    // [24] phi from rvaluevar to rvaluevar::@1 [phi:rvaluevar->rvaluevar::@1]
  // [24] phi rvaluevar::b#2 = 0 [phi:rvaluevar->rvaluevar::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [24] phi rvaluevar::screen#2 = (char *) 1024 [phi:rvaluevar->rvaluevar::@1#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [24] phi rvaluevar::i#2 = 2 [phi:rvaluevar->rvaluevar::@1#2] -- vbuxx=vbuc1 
  ldx #2
  // rvaluevar::@1
__b1:
  // [25] if(rvaluevar::i#2<$a) goto rvaluevar::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // rvaluevar::@3
  // [26] *rvaluevar::screen2 = rvaluevar::b#2 -- _deref_pbuc1=vbuyy 
  sty screen2
  // rvaluevar::@return
  // [27] return 
  rts
  // rvaluevar::@2
__b2:
  // [28] rvaluevar::b#1 = *rvaluevar::screen#2 -- vbuyy=_deref_pbuz1 
  ldy #0
  lda (screen),y
  tay
  // [29] rvaluevar::screen#1 = ++ rvaluevar::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [30] rvaluevar::i#1 = ++ rvaluevar::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [24] phi from rvaluevar::@2 to rvaluevar::@1 [phi:rvaluevar::@2->rvaluevar::@1]
  // [24] phi rvaluevar::b#2 = rvaluevar::b#1 [phi:rvaluevar::@2->rvaluevar::@1#0] -- register_copy 
  // [24] phi rvaluevar::screen#2 = rvaluevar::screen#1 [phi:rvaluevar::@2->rvaluevar::@1#1] -- register_copy 
  // [24] phi rvaluevar::i#2 = rvaluevar::i#1 [phi:rvaluevar::@2->rvaluevar::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

