  // Commodore 64 PRG executable file
.file [name="operator-byte0-lvalue-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using operator byte0() in an lvalue
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label i = 2
  .label j = 3
    // [0] *main::SCREEN = $3039 -- _deref_pwuc1=vwuc2 
  lda #<$3039
  sta SCREEN
  lda #>$3039
  sta SCREEN+1
  // [1] *(main::SCREEN+1*SIZEOF_UNSIGNED_INT) = $3039&$ffffff00|1 -- _deref_pwuc1=vwuc2 
  lda #<$3039&$ffffff00|1
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  lda #>$3039&$ffffff00|1
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // [2] *(main::SCREEN+2*SIZEOF_UNSIGNED_INT) = $3039&$ffffff00|1&$ffff00ff|2*$100 -- _deref_pwuc1=vwuc2 
  lda #<($3039&$ffffff00|1)&$ffff00ff|2*$100
  sta SCREEN+2*SIZEOF_UNSIGNED_INT
  lda #>($3039&$ffffff00|1)&$ffff00ff|2*$100
  sta SCREEN+2*SIZEOF_UNSIGNED_INT+1
  // [3] phi from main to main::@1 [phi:main->main::@1]
  // [3] phi main::i#6 = 3 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #3
  sta.z i
  // [3] phi main::j#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // main::@1
__b1:
  // [4] if(main::j#2<2) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z j
  cmp #2
  bcc __b2
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] main::$12 = main::j#2 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z j
  asl
  tax
  // [7] main::$11 = main::i#6 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [8] main::SCREEN[main::$11] = main::ws[main::$12] -- pwuc1_derefidx_vbuaa=pwuc2_derefidx_vbuxx 
  tay
  lda ws,x
  sta SCREEN,y
  lda ws+1,x
  sta SCREEN+1,y
  // [9] main::i#4 = ++ main::i#6 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [10] main::ws[main::$12] = main::ws[main::$12] byte0= 2 -- pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_setbyte0_vbuc2 
  lda #2
  sta ws,x
  // [11] main::$14 = main::i#4 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [12] main::SCREEN[main::$14] = main::ws[main::$12] -- pwuc1_derefidx_vbuaa=pwuc2_derefidx_vbuxx 
  tay
  lda ws,x
  sta SCREEN,y
  lda ws+1,x
  sta SCREEN+1,y
  // [13] main::i#5 = ++ main::i#4 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [14] main::j#1 = ++ main::j#2 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [3] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [3] phi main::i#6 = main::i#5 [phi:main::@2->main::@1#0] -- register_copy 
  // [3] phi main::j#2 = main::j#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
.segment Data
  ws: .word $5ba0, $8707
}

    // File Data Internal or Ignore

