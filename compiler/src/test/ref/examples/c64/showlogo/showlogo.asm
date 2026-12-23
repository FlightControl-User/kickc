  // Commodore 64 PRG executable file
.file [name="showlogo.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// $D016 Control register #2 Bit#4: MCM Turn Multicolor Mode on/off
  .label VICII_MCM = $10
  /// $D016 Control register #2 Bit#3: CSEL Switch betweem 40 or 38 visible columns
  ///           CSEL|   Display window width   | First X coo. | Last X coo.
  ///           ----+--------------------------+--------------+------------
  ///             0 | 38 characters/304 pixels |   31 ($1f)   |  334 ($14e)
  ///             1 | 40 characters/320 pixels |   24 ($18)   |  343 ($157)
  .label VICII_CSEL = 8
  /// The colors of the C64
  .label BLACK = 0
  .label WHITE = 1
  .label DARK_GREY = $b
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR1 = $22
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR = $21
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR2 = $23
  /// $D016 Control register 2
  /// @see #VICII_CONTROL2
  .label D016 = $d016
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// Color Ram
  .label COLS = $d800
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = 2
  .label end = 4
  .label str = 2
    // memset::@1
  // [17] memset::end#0 = (char *)memset::str#3 + (unsigned int)$28*$19 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z str
  clc
  adc #<$28*$19
  sta.z end
  lda.z str+1
  adc #>$28*$19
  sta.z end+1
  // [18] memset::dst#4 = (char *)memset::str#3
  // [19] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [19] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [20] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [21] return 
  rts
  // memset::@3
__b3:
  // [22] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [23] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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
  .const toD0181_return = (>(SCREEN&$3fff)*4)|(>LOGO)/4&$f

    // variables

    // [0] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [1] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR1) = DARK_GREY -- _deref_pbuc1=vbuc2 
  lda #DARK_GREY
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR1
  // [2] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR1) -- _deref_pbuc1=_deref_pbuc2 
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  // [3] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR2) = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR2
  // [4] phi from main to main::toD0181 [phi:main->main::toD0181]
  // main::toD0181
  // main::@3
  // [5] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [6] *D016 = VICII_MCM|VICII_CSEL -- _deref_pbuc1=vbuc2 
  lda #VICII_MCM|VICII_CSEL
  sta D016
  // [7] call memset
  // [16] phi from main::@3 to memset [phi:main::@3->memset]
  // [16] phi memset::c#4 = BLACK [phi:main::@3->memset#0] -- vbuxx=vbuc1 
  ldx #BLACK
  // [16] phi memset::str#3 = (void *)SCREEN [phi:main::@3->memset#1] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memset.str
  lda #>SCREEN
  sta.z memset.str+1
  jsr memset
  // [8] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [9] call memset
  // [16] phi from main::@4 to memset [phi:main::@4->memset]
  // [16] phi memset::c#4 = WHITE|8 [phi:main::@4->memset#0] -- vbuxx=vbuc1 
  ldx #WHITE|8
  // [16] phi memset::str#3 = (void *)COLS [phi:main::@4->memset#1] -- pvoz1=pvoc1 
  lda #<COLS
  sta.z memset.str
  lda #>COLS
  sta.z memset.str+1
  jsr memset
  // [10] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [10] phi main::ch#2 = 0 [phi:main::@4->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [10] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [10] phi main::ch#2 = main::ch#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [11] SCREEN[main::ch#2] = main::ch#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // [12] main::ch#1 = ++ main::ch#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] if(main::ch#1!=$f0) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$f0
  bne __b1
  // main::@2
__b2:
  // [14] *(SCREEN+$3e7) = ++ *(SCREEN+$3e7) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$3e7
  // kickasm() {{ inc $d020  }}
  inc $d020 
  jmp __b2
}

  // File Data Internal or Ignore
.segment Data
.pc = $2000 "LOGO"
LOGO:
.var logoPic = LoadPicture("logo.png", List().add($444444, $808080, $000000, $ffffff))
    .for (var y=0; y<6	; y++)
        .for (var x=0;x<40; x++)
            .for(var cp=0; cp<8; cp++)
                .byte logoPic.getMulticolorByte(x,cp+y*8)


