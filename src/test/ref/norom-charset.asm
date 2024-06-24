  // Commodore 64 PRG executable file
.file [name="norom-charset.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Generate a charset based on a 5x3 pattern stored in 2 bytes
  // Global constants and variables

    // constants
  .label VICII_MEMORY = $d018
  .label SCREEN = $400
  .label CHARSET = $3000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label charset = 3
  .label c = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::charset#2 = CHARSET+8 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<CHARSET+8
  sta.z charset
  lda #>CHARSET+8
  sta.z charset+1
  // [1] phi main::c#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // main::@1
__b1:
  // [2] if(main::c#2!=4) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #4
  cmp.z c
  bne __b2
  // main::@3
  // [3] *VICII_MEMORY = (char)(unsigned int)SCREEN/$40|(unsigned int)CHARSET/$400 -- _deref_pbuc1=vbuc2 
  lda #SCREEN/$40|CHARSET/$400
  sta VICII_MEMORY
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::$7 = main::c#2 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z c
  asl
  tax
  // [6] gen_char3::dst#0 = main::charset#2
  // [7] gen_char3::spec#0 = charset_spec_row[main::$7] -- vwuz1=pwuc1_derefidx_vbuxx 
  lda charset_spec_row,x
  sta.z gen_char3.spec
  lda charset_spec_row+1,x
  sta.z gen_char3.spec+1
  // [8] call gen_char3
  // [11] phi from main::@2 to gen_char3 [phi:main::@2->gen_char3]
  jsr gen_char3
  // main::@4
  // [9] main::charset#1 = main::charset#2 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z charset
  sta.z charset
  bcc !+
  inc.z charset+1
!:
  // [10] main::c#1 = ++ main::c#2 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::charset#2 = main::charset#1 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi main::c#2 = main::c#1 [phi:main::@4->main::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // gen_char3
// Generate one 5x3 character from a 16-bit char spec
// The 5x3 char is stored as 5x 3-bit rows followed by a zero. %aaabbbcc cdddeee0
// void gen_char3(__zp(5) char *dst, __zp(2) unsigned int spec)
gen_char3: {

    // constants

    // variables

  .label r = 2
  .label dst = 3
  .label spec = 5
    // [12] phi from gen_char3 to gen_char3::@1 [phi:gen_char3->gen_char3::@1]
  // [12] phi gen_char3::r#6 = 0 [phi:gen_char3->gen_char3::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z r
  // [12] phi gen_char3::spec#4 = gen_char3::spec#0 [phi:gen_char3->gen_char3::@1#1] -- register_copy 
  // [12] phi from gen_char3::@5 to gen_char3::@1 [phi:gen_char3::@5->gen_char3::@1]
  // [12] phi gen_char3::r#6 = gen_char3::r#1 [phi:gen_char3::@5->gen_char3::@1#0] -- register_copy 
  // [12] phi gen_char3::spec#4 = gen_char3::spec#1 [phi:gen_char3::@5->gen_char3::@1#1] -- register_copy 
  // gen_char3::@1
__b1:
  // [13] phi from gen_char3::@1 to gen_char3::@2 [phi:gen_char3::@1->gen_char3::@2]
  // [13] phi gen_char3::c#2 = 0 [phi:gen_char3::@1->gen_char3::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [13] phi gen_char3::b#4 = 0 [phi:gen_char3::@1->gen_char3::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // [13] phi gen_char3::spec#2 = gen_char3::spec#4 [phi:gen_char3::@1->gen_char3::@2#2] -- register_copy 
  // [13] phi from gen_char3::@3 to gen_char3::@2 [phi:gen_char3::@3->gen_char3::@2]
  // [13] phi gen_char3::c#2 = gen_char3::c#1 [phi:gen_char3::@3->gen_char3::@2#0] -- register_copy 
  // [13] phi gen_char3::b#4 = gen_char3::b#1 [phi:gen_char3::@3->gen_char3::@2#1] -- register_copy 
  // [13] phi gen_char3::spec#2 = gen_char3::spec#1 [phi:gen_char3::@3->gen_char3::@2#2] -- register_copy 
  // gen_char3::@2
__b2:
  // [14] gen_char3::$0 = byte1  gen_char3::spec#2 -- vbuaa=_byte1_vwuz1 
  lda.z spec+1
  // [15] gen_char3::$1 = gen_char3::$0 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [16] if(gen_char3::$1==0) goto gen_char3::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // gen_char3::@4
  // [17] gen_char3::b#2 = gen_char3::b#4 | 1 -- vbuyy=vbuyy_bor_vbuc1 
  tya
  ora #1
  tay
  // [18] phi from gen_char3::@2 gen_char3::@4 to gen_char3::@3 [phi:gen_char3::@2/gen_char3::@4->gen_char3::@3]
  // [18] phi gen_char3::b#3 = gen_char3::b#4 [phi:gen_char3::@2/gen_char3::@4->gen_char3::@3#0] -- register_copy 
  // gen_char3::@3
__b3:
  // [19] gen_char3::b#1 = gen_char3::b#3 << 1 -- vbuyy=vbuyy_rol_1 
  tya
  asl
  tay
  // [20] gen_char3::spec#1 = gen_char3::spec#2 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z spec
  rol.z spec+1
  // [21] gen_char3::c#1 = ++ gen_char3::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [22] if(gen_char3::c#1!=3) goto gen_char3::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b2
  // gen_char3::@5
  // [23] gen_char3::dst#0[gen_char3::r#6] = gen_char3::b#1 -- pbuz1_derefidx_vbuz2=vbuyy 
  tya
  ldy.z r
  sta (dst),y
  // [24] gen_char3::r#1 = ++ gen_char3::r#6 -- vbuz1=_inc_vbuz1 
  inc.z r
  // [25] if(gen_char3::r#1!=5) goto gen_char3::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #5
  cmp.z r
  bne __b1
  // gen_char3::@return
  // [26] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Stores chars as 15 bits (in 2 bytes) specifying the 3x5
  // The 5x3 char is stored as 5x 3-bit rows followed by a zero. %aaabbbcc cdddeee0
  charset_spec_row: .word $f7da, $f7de, $f24e, $d6de

