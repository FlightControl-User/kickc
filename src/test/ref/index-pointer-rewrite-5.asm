  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// 16bit array with 8bit index
// Fibonacci calculation uses adjacent indices inside the loop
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

    // variables

  .label i = 2
  .label main__1 = 3
  .label main__3 = 4
    // [0] *fibs = 0 -- _deref_pwuc1=vbuc2 
  lda #<0
  sta fibs
  sta fibs+1
  // [1] *(fibs+1*SIZEOF_UNSIGNED_INT) = 1 -- _deref_pwuc1=vbuc2 
  lda #<1
  sta fibs+1*SIZEOF_UNSIGNED_INT
  lda #>1
  sta fibs+1*SIZEOF_UNSIGNED_INT+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  sta.z i
  // main::@1
__b1:
  // [3] if(main::i#2<$19-2) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$19-2
  bcc __b2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::$1 = main::i#2 + 2 -- vbuz1=vbuz2_plus_2 
  lda.z i
  clc
  adc #2
  sta.z main__1
  // [6] main::$2 = main::i#2 + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z i
  inx
  // [7] main::$6 = main::i#2 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z i
  asl
  tay
  // [8] main::$7 = main::$2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [9] main::$3 = fibs[main::$6] + fibs[main::$7] -- vwuz1=pwuc1_derefidx_vbuyy_plus_pwuc1_derefidx_vbuaa 
  tax
  clc
  lda fibs,x
  adc fibs,y
  sta.z main__3
  lda fibs+1,x
  adc fibs+1,y
  sta.z main__3+1
  // [10] main::$8 = main::$1 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z main__1
  asl
  // [11] fibs[main::$8] = main::$3 -- pwuc1_derefidx_vbuaa=vwuz1 
  tay
  lda.z main__3
  sta fibs,y
  lda.z main__3+1
  sta fibs+1,y
  // [12] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [2] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  fibs: .fill 2*$19, 0

