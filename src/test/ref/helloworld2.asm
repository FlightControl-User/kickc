  // Commodore 64 PRG executable file
.file [name="helloworld2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print2
  // [5] phi from main to print2 [phi:main->print2]
  // [5] phi print2::at#4 = screen [phi:main->print2#0] -- pbuz1=pbuc1 
  lda #<screen
  sta.z print2.at
  lda #>screen
  sta.z print2.at+1
  jsr print2
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print2
  // [5] phi from main::@1 to print2 [phi:main::@1->print2]
  // [5] phi print2::at#4 = screen+$50 [phi:main::@1->print2#0] -- pbuz1=pbuc1 
  lda #<screen+$50
  sta.z print2.at
  lda #>screen+$50
  sta.z print2.at+1
  jsr print2
  // main::@return
  // [4] return 
  rts
.segment Data
  hello: .text "hello world!"
  .byte 0
}

    // code segment
.segment Code
  // print2
// void print2(__zp(2) char *at, char *msg)
print2: {

    // constants

    // variables

  .label at = 2
    // [6] phi from print2 to print2::@1 [phi:print2->print2::@1]
  // [6] phi print2::j#2 = 0 [phi:print2->print2::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [6] phi print2::i#2 = 0 [phi:print2->print2::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // print2::@1
__b1:
  // [7] if(0!=main::hello[print2::i#2]) goto print2::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda main.hello,x
  cmp #0
  bne __b2
  // print2::@return
  // [8] return 
  rts
  // print2::@2
__b2:
  // [9] print2::at#4[print2::j#2] = main::hello[print2::i#2] -- pbuz1_derefidx_vbuyy=pbuc1_derefidx_vbuxx 
  lda main.hello,x
  sta (at),y
  // [10] print2::j#1 = print2::j#2 + 2 -- vbuyy=vbuyy_plus_2 
  iny
  iny
  // [11] print2::i#1 = ++ print2::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] phi from print2::@2 to print2::@1 [phi:print2::@2->print2::@1]
  // [6] phi print2::j#2 = print2::j#1 [phi:print2::@2->print2::@1#0] -- register_copy 
  // [6] phi print2::i#2 = print2::i#1 [phi:print2::@2->print2::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

