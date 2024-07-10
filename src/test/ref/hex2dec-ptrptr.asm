  // Commodore 64 PRG executable file
.file [name="hex2dec-ptrptr.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Testing binary to hex conversion using pointer to pointer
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

    // [1] call cls
  // [13] phi from main to cls [phi:main->cls]
  jsr cls
  // main::@1
  // [2] utoa16w::dst = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z utoa16w.dst
  lda #>$400
  sta.z utoa16w.dst+1
  // [3] call utoa16w
  // [19] phi from main::@1 to utoa16w [phi:main::@1->utoa16w]
  // [19] phi utoa16w::value#5 = 0 [phi:main::@1->utoa16w#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z utoa16w.value
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@2
  // [4] utoa16w::dst = (char *) 1024+$28 -- pbuz1=pbuc1 
  lda #<$400+$28
  sta.z utoa16w.dst
  lda #>$400+$28
  sta.z utoa16w.dst+1
  // [5] call utoa16w
  // [19] phi from main::@2 to utoa16w [phi:main::@2->utoa16w]
  // [19] phi utoa16w::value#5 = $4d2 [phi:main::@2->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$4d2
  sta.z utoa16w.value
  lda #>$4d2
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@3
  // [6] utoa16w::dst = (char *) 1024+$28+$28 -- pbuz1=pbuc1 
  lda #<$400+$28+$28
  sta.z utoa16w.dst
  lda #>$400+$28+$28
  sta.z utoa16w.dst+1
  // [7] call utoa16w
  // [19] phi from main::@3 to utoa16w [phi:main::@3->utoa16w]
  // [19] phi utoa16w::value#5 = $162e [phi:main::@3->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$162e
  sta.z utoa16w.value
  lda #>$162e
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@4
  // [8] utoa16w::dst = (char *) 1024+$28+$28+$28 -- pbuz1=pbuc1 
  lda #<$400+$28+$28+$28
  sta.z utoa16w.dst
  lda #>$400+$28+$28+$28
  sta.z utoa16w.dst+1
  // [9] call utoa16w
  // [19] phi from main::@4 to utoa16w [phi:main::@4->utoa16w]
  // [19] phi utoa16w::value#5 = $270f [phi:main::@4->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$270f
  sta.z utoa16w.value
  lda #>$270f
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@5
  // [10] utoa16w::dst = (char *) 1024+$28+$28+$28+$28 -- pbuz1=pbuc1 
  lda #<$400+$28+$28+$28+$28
  sta.z utoa16w.dst
  lda #>$400+$28+$28+$28+$28
  sta.z utoa16w.dst+1
  // [11] call utoa16w
  // [19] phi from main::@5 to utoa16w [phi:main::@5->utoa16w]
  // [19] phi utoa16w::value#5 = $e608 [phi:main::@5->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$e608
  sta.z utoa16w.value
  lda #>$e608
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // cls
// void cls()
cls: {

    // constants
  .label screen = $400

    // variables

  .label sc = 2
    // [14] phi from cls to cls::@1 [phi:cls->cls::@1]
  // [14] phi cls::sc#2 = cls::screen [phi:cls->cls::@1#0] -- pbuz1=pbuc1 
  lda #<screen
  sta.z sc
  lda #>screen
  sta.z sc+1
  // [14] phi from cls::@1 to cls::@1 [phi:cls::@1->cls::@1]
  // [14] phi cls::sc#2 = cls::sc#1 [phi:cls::@1->cls::@1#0] -- register_copy 
  // cls::@1
__b1:
  // [15] *cls::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [16] cls::sc#1 = ++ cls::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [17] if(cls::sc#1!=cls::screen+$3e7+1) goto cls::@1 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sc+1
  cmp #>screen+$3e7+1
  bne __b1
  lda.z sc
  cmp #<screen+$3e7+1
  bne __b1
  // cls::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // utoa16w
// Hexadecimal utoa() for an unsigned int (16bits)
// void utoa16w(__zp(2) unsigned int value, __zp(4) char * volatile dst)
utoa16w: {

    // constants

    // variables

  .label dst = 4
  .label value = 2
    // [20] utoa16w::$0 = byte1  utoa16w::value#5 -- vbuaa=_byte1_vwuz1 
  lda.z value+1
  // [21] utoa16n::nybble#0 = utoa16w::$0 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [22] call utoa16n
  // [40] phi from utoa16w to utoa16n [phi:utoa16w->utoa16n]
  // [40] phi utoa16n::started#7 = 0 [phi:utoa16w->utoa16n#0] -- vbuxx=vbuc1 
  ldx #0
  // [40] phi utoa16n::nybble#4 = utoa16n::nybble#0 [phi:utoa16w->utoa16n#1] -- register_copy 
  jsr utoa16n
  // [23] utoa16n::return#0 = utoa16n::return#4
  // utoa16w::@1
  // [24] utoa16w::started#1 = utoa16n::return#0
  // [25] utoa16w::$3 = byte1  utoa16w::value#5 -- vbuaa=_byte1_vwuz1 
  lda.z value+1
  // [26] utoa16n::nybble#1 = utoa16w::$3 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [27] utoa16n::started#1 = utoa16w::started#1
  // [28] call utoa16n
  // [40] phi from utoa16w::@1 to utoa16n [phi:utoa16w::@1->utoa16n]
  // [40] phi utoa16n::started#7 = utoa16n::started#1 [phi:utoa16w::@1->utoa16n#0] -- register_copy 
  // [40] phi utoa16n::nybble#4 = utoa16n::nybble#1 [phi:utoa16w::@1->utoa16n#1] -- register_copy 
  jsr utoa16n
  // [29] utoa16n::return#1 = utoa16n::return#4
  // utoa16w::@2
  // [30] utoa16w::started#2 = utoa16n::return#1
  // [31] utoa16w::$6 = byte0  utoa16w::value#5 -- vbuaa=_byte0_vwuz1 
  lda.z value
  // [32] utoa16n::nybble#2 = utoa16w::$6 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [33] utoa16n::started#2 = utoa16w::started#2
  // [34] call utoa16n
  // [40] phi from utoa16w::@2 to utoa16n [phi:utoa16w::@2->utoa16n]
  // [40] phi utoa16n::started#7 = utoa16n::started#2 [phi:utoa16w::@2->utoa16n#0] -- register_copy 
  // [40] phi utoa16n::nybble#4 = utoa16n::nybble#2 [phi:utoa16w::@2->utoa16n#1] -- register_copy 
  jsr utoa16n
  // utoa16w::@3
  // [35] utoa16w::$9 = byte0  utoa16w::value#5 -- vbuaa=_byte0_vwuz1 
  lda.z value
  // [36] utoa16n::nybble#3 = utoa16w::$9 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [37] call utoa16n
  // [40] phi from utoa16w::@3 to utoa16n [phi:utoa16w::@3->utoa16n]
  // [40] phi utoa16n::started#7 = 1 [phi:utoa16w::@3->utoa16n#0] -- vbuxx=vbuc1 
  ldx #1
  // [40] phi utoa16n::nybble#4 = utoa16n::nybble#3 [phi:utoa16w::@3->utoa16n#1] -- register_copy 
  jsr utoa16n
  // utoa16w::@4
  // [38] *utoa16w::dst = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (dst),y
  // utoa16w::@return
  // [39] return 
  rts
}

    // code segment
.segment Code
  // utoa16n
// Hexadecimal utoa() for a single nybble
// __register(X) char utoa16n(__register(A) char nybble, unsigned int **dst, __register(X) char started)
utoa16n: {

    // constants

    // variables

    // [41] if(utoa16n::nybble#4==0) goto utoa16n::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // [43] phi from utoa16n to utoa16n::@1 [phi:utoa16n->utoa16n::@1]
  // [43] phi utoa16n::return#4 = 1 [phi:utoa16n->utoa16n::@1#0] -- vbuxx=vbuc1 
  ldx #1
  // [42] phi from utoa16n to utoa16n::@3 [phi:utoa16n->utoa16n::@3]
  // utoa16n::@3
  // [43] phi from utoa16n::@3 to utoa16n::@1 [phi:utoa16n::@3->utoa16n::@1]
  // [43] phi utoa16n::return#4 = utoa16n::started#7 [phi:utoa16n::@3->utoa16n::@1#0] -- register_copy 
  // utoa16n::@1
__b1:
  // [44] if(utoa16n::return#4==0) goto utoa16n::@return -- vbuxx_eq_0_then_la1 
  cpx #0
  beq __breturn
  // utoa16n::@2
  // [45] *(*(&utoa16w::dst)) = DIGITS[utoa16n::nybble#4] -- _deref_(_deref_qbuc1)=pbuc2_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy.z utoa16w.dst
  sty.z $fe
  ldy.z utoa16w.dst+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [46] *(&utoa16w::dst) = ++ *(&utoa16w::dst) -- _deref_qbuc1=_inc__deref_qbuc1 
  inc.z utoa16w.dst
  bne !+
  inc.z utoa16w.dst+1
!:
  // utoa16n::@return
__breturn:
  // [47] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Digits used for utoa()
  DIGITS: .text "0123456789abcdef"
  .byte 0

