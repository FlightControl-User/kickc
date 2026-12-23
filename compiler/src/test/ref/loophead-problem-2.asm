  // Commodore 64 PRG executable file
.file [name="loophead-problem-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Call returns wrong value
// Reported by Clay Cowgill as an NPE (which has been fixed - but this return-value problem has popped up instead)
// Caused by constant loop head unroll
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [1] call scan_for_lowest
  // [11] phi from main to scan_for_lowest [phi:main->scan_for_lowest]
  jsr scan_for_lowest
  // [2] scan_for_lowest::return#0 = scan_for_lowest::lowest#2 -- vbuaa=vbuz1 
  lda.z scan_for_lowest.lowest
  // main::@1
  // [3] main::hit_check#0 = scan_for_lowest::return#0
  // [4] *main::screen = main::hit_check#0 -- _deref_pbuc1=vbuaa 
  sta screen
  // [5] main::$4 = main::hit_check#0 << 1 -- vbuxx=vbuaa_rol_1 
  asl
  tax
  // [6] main::$1 = byte0  ball_y[main::$4] -- vbuaa=_byte0_pwsc1_derefidx_vbuxx 
  lda ball_y,x
  // [7] *(main::screen+2) = main::$1 -- _deref_pbuc1=vbuaa 
  sta screen+2
  // [8] main::$2 = byte1  ball_y[main::$4] -- vbuaa=_byte1_pwsc1_derefidx_vbuxx 
  lda ball_y+1,x
  // [9] *(main::screen+3) = main::$2 -- _deref_pbuc1=vbuaa 
  sta screen+3
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // scan_for_lowest
// __register(A) char scan_for_lowest()
scan_for_lowest: {

    // constants

    // variables

  .label height = 2
  .label lowest = 4
    // [12] phi from scan_for_lowest to scan_for_lowest::@1 [phi:scan_for_lowest->scan_for_lowest::@1]
  // [12] phi scan_for_lowest::lowest#2 = $ff [phi:scan_for_lowest->scan_for_lowest::@1#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z lowest
  // [12] phi scan_for_lowest::height#2 = $258 [phi:scan_for_lowest->scan_for_lowest::@1#1] -- vwsz1=vwsc1 
  lda #<$258
  sta.z height
  lda #>$258
  sta.z height+1
  // [12] phi scan_for_lowest::i#2 = 0 [phi:scan_for_lowest->scan_for_lowest::@1#2] -- vbuyy=vbuc1 
  ldy #0
  // scan_for_lowest::@1
__b1:
  // [13] if(scan_for_lowest::i#2<8) goto scan_for_lowest::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #8
  bcc __b2
  // scan_for_lowest::@return
  // [14] return 
  rts
  // scan_for_lowest::@2
__b2:
  // [15] scan_for_lowest::$4 = scan_for_lowest::i#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [16] if(ball_y[scan_for_lowest::$4]>=scan_for_lowest::height#2) goto scan_for_lowest::@3 -- pwsc1_derefidx_vbuxx_ge_vwsz1_then_la1 
  lda ball_y,x
  cmp.z height
  lda ball_y+1,x
  sbc.z height+1
  bvc !+
  eor #$80
!:
  bpl __b3
  // scan_for_lowest::@4
  // [17] scan_for_lowest::height#1 = ball_y[scan_for_lowest::$4] -- vwsz1=pwsc1_derefidx_vbuxx 
  lda ball_y,x
  sta.z height
  lda ball_y+1,x
  sta.z height+1
  // [18] scan_for_lowest::lowest#8 = scan_for_lowest::i#2 -- vbuz1=vbuyy 
  sty.z lowest
  // [19] phi from scan_for_lowest::@2 scan_for_lowest::@4 to scan_for_lowest::@3 [phi:scan_for_lowest::@2/scan_for_lowest::@4->scan_for_lowest::@3]
  // [19] phi scan_for_lowest::lowest#4 = scan_for_lowest::lowest#2 [phi:scan_for_lowest::@2/scan_for_lowest::@4->scan_for_lowest::@3#0] -- register_copy 
  // [19] phi scan_for_lowest::height#4 = scan_for_lowest::height#2 [phi:scan_for_lowest::@2/scan_for_lowest::@4->scan_for_lowest::@3#1] -- register_copy 
  // scan_for_lowest::@3
__b3:
  // [20] scan_for_lowest::i#1 = ++ scan_for_lowest::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [12] phi from scan_for_lowest::@3 to scan_for_lowest::@1 [phi:scan_for_lowest::@3->scan_for_lowest::@1]
  // [12] phi scan_for_lowest::lowest#2 = scan_for_lowest::lowest#4 [phi:scan_for_lowest::@3->scan_for_lowest::@1#0] -- register_copy 
  // [12] phi scan_for_lowest::height#2 = scan_for_lowest::height#4 [phi:scan_for_lowest::@3->scan_for_lowest::@1#1] -- register_copy 
  // [12] phi scan_for_lowest::i#2 = scan_for_lowest::i#1 [phi:scan_for_lowest::@3->scan_for_lowest::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  ball_y: .word $32, $64, -$c8, $c, -$64, $4b, 0, -$79

