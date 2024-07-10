  // Commodore 64 PRG executable file
.file [name="address-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as at a hard-coded address
// Incrementing a load/store variable will result in cause two *SIZEOF's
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
  .const ch = $102

    // variables

  .label i = 3
    // [0] main::i = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [1] if(main::i<8) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #8
  bcc __b2
  // main::@return
  // [2] return 
  rts
  // main::@2
__b2:
  // [3] main::$1 = main::i << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [4] SCREEN[main::$1] = main::ch -- pwuc1_derefidx_vbuaa=vwuc2 
  tay
  lda #<ch
  sta SCREEN,y
  lda #>ch
  sta SCREEN+1,y
  // [5] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  // [6] main::$2 = main::i << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [7] SCREEN[main::$2] = main::ch -- pwuc1_derefidx_vbuaa=vwuc2 
  tay
  lda #<ch
  sta SCREEN,y
  lda #>ch
  sta SCREEN+1,y
  // [8] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  jmp __b1
}

    // File Data Internal or Ignore

