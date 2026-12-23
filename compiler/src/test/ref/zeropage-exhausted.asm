  // Commodore 64 PRG executable file
.file [name="zeropage-exhausted.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests warning when running out of zeropage-addresses for variables
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// And then allocate a 2-byte-variable
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwsm1=vwsc1 
  lda #<0
  sta i
  sta i+1
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vwsm1_lt_vwuc1_then_la1 
  lda i+1
  bmi __b2
  cmp #>$a
  bcc __b2
  bne !+
  lda i
  cmp #<$a
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = (char)main::i#2 -- vbuaa=_byte_vwsm1 
  lda i
  // [5] main::$1 = main::$2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [6] main::SCREEN[main::$1] = main::i#2 -- pwsc1_derefidx_vbuaa=vwsm1 
  tay
  lda i
  sta SCREEN,y
  lda i+1
  sta SCREEN+1,y
  // [7] main::i#1 = ++ main::i#2 -- vwsm1=_inc_vwsm1 
  inc i
  bne !+
  inc i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  i: .word 0
}

    // File Data Internal or Ignore

