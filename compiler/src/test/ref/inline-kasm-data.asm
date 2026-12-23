  // Commodore 64 PRG executable file
.file [name="inline-kasm-data.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of inline kickasm data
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

  .label cols = 2
  .label screen = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::cols#2 = (char *) 55296 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$d800
  sta.z cols
  lda #>$d800
  sta.z cols+1
  // [1] phi main::screen#2 = (char *) 1024 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::cols#2 = main::cols#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::screen#2 = main::screen#1 [phi:main::@1->main::@1#1] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [2] main::sin#0 = sintab[main::i#2] -- vbuyy=pbuc1_derefidx_vbuxx 
  ldy sintab,x
  // [3] main::screen#2[main::sin#0] = '*' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #'*'
  sta (screen),y
  // [4] main::screen#1 = main::screen#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [5] main::cols#2[main::sin#0] = 1 -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #1
  sta (cols),y
  // [6] main::cols#1 = main::cols#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z cols
  sta.z cols
  bcc !+
  inc.z cols+1
!:
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::i#1!=$19) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$19
  bne __b1
  // main::@return
  // [9] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
.pc = $1000 "sintab"
sintab:
.fill 25, 20 + 20*sin(toRadians(i*360/25))


