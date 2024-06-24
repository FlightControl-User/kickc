  .file [name="xmega65.bin", type="bin", segments="XMega65Bin"]
.segmentdef XMega65Bin [segments="Syscall, Code, Data, Stack, Zeropage"]
.segmentdef Syscall [start=$8000, max=$81ff]
.segmentdef Code [start=$8200, min=$8200, max=$bdff]
.segmentdef Data [startAfter="Code", min=$8200, max=$bdff]
.segmentdef Stack [min=$be00, max=$beff, fill]
.segmentdef Zeropage [min=$bf00, max=$bfff, fill]
    // File Comments
// XMega65 Kernal Development Template
// Each function of the kernal is a no-args function
// The functions are placed in the SYSCALLS table surrounded by JMP and NOP
  // Global constants and variables

    // constants
  .label BLACK = 0
  .label WHITE = 1
  .label JMP = $4c
  .label NOP = $ea
  .label RASTER = $d012
  .label VICII_MEMORY = $d018
  .label SCREEN = $400
  .label BG_COLOR = $d021
  .label COLS = $d800

    // variables

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label str = 2
  .label dst = 2
  .label end = 4
    // memset::@1
  // [18] memset::end#0 = (char *)memset::str#3 + (unsigned int)$28*$19 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z str
  clc
  adc #<$28*$19
  sta.z end
  lda.z str+1
  adc #>$28*$19
  sta.z end+1
  // [19] memset::dst#4 = (char *)memset::str#3
  // [20] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [20] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [21] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [22] return 
  rts
  // memset::@3
__b3:
  // [23] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [24] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label sc = 6
  .label msg = 8
    // [4] *VICII_MEMORY = $14 -- _deref_pbuc1=vbuc2 
  // Initialize screen memory
  lda #$14
  sta VICII_MEMORY
  // [5] call memset
// Init screen/colors
  // [17] phi from main to memset [phi:main->memset]
  // [17] phi memset::c#4 = ' ' [phi:main->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [17] phi memset::str#3 = (void *)SCREEN [phi:main->memset#1] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memset.str
  lda #>SCREEN
  sta.z memset.str+1
  jsr memset
  // [6] phi from main to main::@6 [phi:main->main::@6]
  // main::@6
  // [7] call memset
  // [17] phi from main::@6 to memset [phi:main::@6->memset]
  // [17] phi memset::c#4 = WHITE [phi:main::@6->memset#0] -- vbuxx=vbuc1 
  ldx #WHITE
  // [17] phi memset::str#3 = (void *)COLS [phi:main::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLS
  sta.z memset.str
  lda #>COLS
  sta.z memset.str+1
  jsr memset
  // [8] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [8] phi main::sc#2 = SCREEN+$28 [phi:main::@6->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN+$28
  sta.z sc
  lda #>SCREEN+$28
  sta.z sc+1
  // [8] phi main::msg#2 = MESSAGE [phi:main::@6->main::@1#1] -- pbuz1=pbuc1 
  lda #<MESSAGE
  sta.z msg
  lda #>MESSAGE
  sta.z msg+1
  // main::@1
__b1:
  // [9] if(0!=*main::msg#2) goto main::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b2
  // main::@3
__b3:
  // [10] if(*RASTER==$36) goto main::@4 -- _deref_pbuc1_eq_vbuc2_then_la1 
  lda #$36
  cmp RASTER
  beq __b4
  // main::@7
  // [11] if(*RASTER==$42) goto main::@4 -- _deref_pbuc1_eq_vbuc2_then_la1 
  lda #$42
  cmp RASTER
  beq __b4
  // main::@5
  // [12] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BG_COLOR
  jmp __b3
  // main::@4
__b4:
  // [13] *BG_COLOR = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta BG_COLOR
  jmp __b3
  // main::@2
__b2:
  // [14] *main::sc#2 = *main::msg#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (msg),y
  sta (sc),y
  // [15] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [16] main::msg#1 = ++ main::msg#2 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [8] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [8] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [8] phi main::msg#2 = main::msg#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // syscall1
// void syscall1()
syscall1: {

    // constants

    // variables

    // [2] *(SCREEN+$4f) = '>' -- _deref_pbuc1=vbuc2 
  lda #'>'
  sta SCREEN+$4f
  // syscall1::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // syscall2
// void syscall2()
syscall2: {

    // constants

    // variables

    // [0] *(SCREEN+$4e) = '<' -- _deref_pbuc1=vbuc2 
  lda #'<'
  sta SCREEN+$4e
  // syscall2::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text "hello world!"
  .byte 0
.segment Syscall
  SYSCALLS: .byte JMP
  .word syscall1
  .byte NOP, JMP
  .word syscall2
  .byte NOP
.segment Syscall
  .align $100
  SYSCALL_RESET: .byte JMP
  .word main
  .byte NOP

