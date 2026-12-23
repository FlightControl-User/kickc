  // Commodore 64 PRG executable file
.file [name="var-register-zp.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as register on a specific ZP address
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

  .label i = 2
  .label j = 4
  .label k = 6
  .label main__4 = 6
    // [0] main::i = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] main::j = 0 -- vwsz1=vwsc1 
  sta.z j
  sta.z j+1
  // main::@1
__b1:
  // [2] if(main::i<4) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #4
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = main::i << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [5] SCREEN[main::$2] = main::j -- pwsc1_derefidx_vbuaa=vwsz1 
  tay
  lda.z j
  sta SCREEN,y
  lda.z j+1
  sta SCREEN+1,y
  // [6] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  // [7] main::j = ++ main::j -- vwsz1=_inc_vwsz1 
  inc.z j
  bne !+
  inc.z j+1
!:
  // [8] main::$4 = (int)main::i -- vwsz1=_sword_vbuz2 
  lda.z i
  sta.z main__4
  lda #0
  sta.z main__4+1
  // [9] main::k#0 = main::$4 << 1 -- vwsz1=vwsz1_rol_1 
  asl.z k
  rol.z k+1
  // [10] main::$3 = main::i << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [11] SCREEN[main::$3] = main::k#0 -- pwsc1_derefidx_vbuaa=vwsz1 
  tay
  lda.z k
  sta SCREEN,y
  lda.z k+1
  sta SCREEN+1,y
  // [12] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  jmp __b1
}

    // File Data Internal or Ignore

