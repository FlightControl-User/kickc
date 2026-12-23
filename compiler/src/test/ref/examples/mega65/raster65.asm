  .cpu _45gs02// MEGA65 platform executable starting in C64 mode.
.file [name="raster65.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Raster65 Demo re-implementation in C by Jesper Gravgaard
// Based on RASTER65 assembler demo made in 2015 and updated in 2020 by DEFT 
// https://mega.scryptos.com/sharefolder/MEGA/MEGA65+filehost
// https://www.forum64.de/index.php?thread/104591-xemu-vic-iv-implementation-update/&postID=1560511#post1560511
/// @file
/// MEGA65 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// Value that disables all CIA interrupts when stored to the CIA Interrupt registers
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  /// VICII IRQ Status/Enable Raster
  // @see #IRQ_ENABLE #IRQ_STATUS
  ///  0 | RST| Reaching a certain raster line. The line is specified by writing
  ///    |    | to register 0xd012 and bit 7 of $d011 and internally stored by
  ///    |    | the VIC for the raster compare. The test for reaching the
  ///    |    | interrupt raster line is done in cycle 0 of every line (for line
  ///    |    | 0, in cycle 1).
  .label IRQ_RASTER = 1
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  // Logo start screen row 
  .label LOGO_ROW = 3
  // Scroll screen row
  .label SCROLL_ROW = $d
  // Greeting screen row
  .label GREET_ROW = $14
  // y rasterline where IRQ starts
  .label IRQ_Y = $16
  // y rasterline where scrolly starts
  .label SCROLL_Y = $66
  // size of raster behind scrolly
  .label SCROLL_BLACKBARS = $13
  // The number of raster lines
  .label RASTER_LINES = $d8
  // The number of greetings
  .label GREET_COUNT = $f
  .label OFFSET_STRUCT_MOS4569_VICIII_KEY = $2f
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLB = $31
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLC = $54
  .label OFFSET_STRUCT_MOS6526_CIA_INTERRUPT = $d
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_CONTROL1 = $11
  .label OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE = $1a
  .label OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO = $5c
  .label OFFSET_STRUCT_MEGA65_VICIV_RASLINE0 = $6f
  .label OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS = $19
  .label OFFSET_STRUCT_MOS6569_VICII_CONTROL2 = $16
  .label OFFSET_STRUCT_MOS4569_VICIII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS4569_VICIII_BG_COLOR = $21
  .label OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO = $4c
  .label OFFSET_STRUCT_MEGA65_VICIV_CHRXSCL = $5a
  .label SIZEOF_CHAR = 1
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// The VIC III MOS 4567/4569
  .label VICIII = $d000
  /// The VIC IV
  .label VICIV = $d000
  /// Palette RED
  .label PALETTE_RED = $d100
  /// Palette GREEN
  .label PALETTE_GREEN = $d200
  /// Palette BLUE
  .label PALETTE_BLUE = $d300
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00
  /// The vector used when the HARDWARE serves IRQ interrupts
  .label HARDWARE_IRQ = $fffe
  // Pointer to the song init routine
  .label songInit = SONG
  // Pointer to the song play routine
  .label songPlay = SONG+3

    // variables

  .label greet_idx = 0
  .label greet_zoomx = 1
  .label scroll_ptr = 2
  .label scroll_soft = 4
  .label sin_idx = 5
    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $28*$19
  .label str = DEFAULT_SCREEN
  .label end = str+num

    // variables

  .label dst = 6
    // [145] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [145] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [146] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [147] return 
  rts
  // memset::@2
__b2:
  // [148] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [149] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inw.z dst
  // [145] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [145] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [111] *((char *)VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY) = $47 -- _deref_pbuc1=vbuc2 
  // Enable MEGA65 features
  ldz #$47
  stz VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY
  // [112] *((char *)VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY) = $53 -- _deref_pbuc1=vbuc2 
  ldz #$53
  stz VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY
  // [113] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) | $40 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable 48MHz fast mode
  lda #$40
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  // [114] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) | $40 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  lda #$40
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  // asm { lda#0  }
  // Initialize music
  lda #0
  // [116] callexecute *songInit  -- call__deref_pprc1 
  jsr songInit
  // [117] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [118] call memset
// Clear screen 
  // [144] phi from main::@1 to memset [phi:main::@1->memset]
  jsr memset
  // [119] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [119] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
// Put MEGA logo on screen
  // main::@2
__b2:
  // [120] if(main::i1#2<$bc*SIZEOF_CHAR) goto main::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$bc*SIZEOF_CHAR
  bcc __b3
  // [121] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // [121] phi main::i2#2 = 0 [phi:main::@2->main::@4#0] -- vbuxx=vbuc1 
  ldx #0
// Put '*' as default greeting
  // main::@4
__b4:
  // [122] if(main::i2#2<$28) goto main::@5 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b5
  // [123] phi from main::@4 to main::@6 [phi:main::@4->main::@6]
  // [123] phi main::i#2 = 0 [phi:main::@4->main::@6#0] -- vbuxx=vbuc1 
  ldx #0
  // [123] phi from main::@6 to main::@6 [phi:main::@6->main::@6]
  // [123] phi main::i#2 = main::i#1 [phi:main::@6->main::@6#0] -- register_copy 
  // main::@6
__b6:
  // [124] PALETTE_RED[main::i#2] = PAL_RED[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda PAL_RED,x
  sta PALETTE_RED,x
  // [125] PALETTE_GREEN[main::i#2] = PAL_GREEN[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda PAL_GREEN,x
  sta PALETTE_GREEN,x
  // [126] PALETTE_BLUE[main::i#2] = PAL_BLUE[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda PAL_BLUE,x
  sta PALETTE_BLUE,x
  // [127] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [128] if(main::i#1!=0) goto main::@6 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b6
  // main::@7
  // asm { sei  }
  // Set up raster interrupts C64 style
  sei
  // [130] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  ldz #CIA_INTERRUPT_CLEAR_ALL
  stz CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [131] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) = IRQ_Y -- _deref_pbuc1=vbuc2 
  // Set raster line to 0x16
  ldz #IRQ_Y
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // [132] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  lda #$7f
  and VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  // [133] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  ldz #IRQ_RASTER
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE
  // [134] *HARDWARE_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta HARDWARE_IRQ
  lda #>irq
  sta HARDWARE_IRQ+1
  // [135] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // no kernal or BASIC rom visible
  ldz #PROCPORT_DDR_MEMORY_MASK
  stz.z PROCPORT_DDR
  // [136] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  ldz #PROCPORT_RAM_IO
  stz.z PROCPORT
  // [137] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO) = 1 -- _deref_pbuc1=vbuc2 
  // open sideborder
  ldz #1
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO
  // asm { cli  }
  // Enable IRQ
  cli
  // [139] phi from main::@7 main::@8 to main::@8 [phi:main::@7/main::@8->main::@8]
  // main::@8
__b8:
  jmp __b8
  // main::@5
__b5:
  // [140] (DEFAULT_SCREEN+GREET_ROW*$28)[main::i2#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta DEFAULT_SCREEN+GREET_ROW*$28,x
  // [141] main::i2#1 = ++ main::i2#2 -- vbuxx=_inc_vbuxx 
  inx
  // [121] phi from main::@5 to main::@4 [phi:main::@5->main::@4]
  // [121] phi main::i2#2 = main::i2#1 [phi:main::@5->main::@4#0] -- register_copy 
  jmp __b4
  // main::@3
__b3:
  // [142] (DEFAULT_SCREEN+LOGO_ROW*$28)[main::i1#2] = MEGA_LOGO[main::i1#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MEGA_LOGO,x
  sta DEFAULT_SCREEN+LOGO_ROW*$28,x
  // [143] main::i1#1 = ++ main::i1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [119] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [119] phi main::i1#2 = main::i1#1 [phi:main::@3->main::@2#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // irq
// BIG INTERRUPT LOOP
// void irq()
irq: {

    // constants

    // variables

  .label barcnt = 8
  .label line = 9
  .label sin_bar = $a
    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  pha
  phx
  phy
  phz
  // [9] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_RASLINE0) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_RASLINE0) | $80 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // force NTSC every frame (hehe)
  lda #$80
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_RASLINE0
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_RASLINE0
  // [10] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  ldz #IRQ_RASTER
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS
  // [11] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2) = 0 -- _deref_pbuc1=vbuc2 
  // reset x scroll
  ldz #0
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2
  // [12] sin_idx = ++ sin_idx -- vbuz1=_inc_vbuz1 
  inc.z sin_idx
  // [13] irq::wobble_idx#0 = sin_idx -- vbuxx=vbuz1 
  // Generate Raster Bars and more
  ldx.z sin_idx
  // [14] phi from irq to irq::@2 [phi:irq->irq::@2]
  // [14] phi irq::wobble_idx#10 = irq::wobble_idx#0 [phi:irq->irq::@2#0] -- register_copy 
  // [14] phi irq::line#10 = 0 [phi:irq->irq::@2#1] -- vbuz1=vbuc1 
  stz.z line
  // irq::@2
__b2:
  // [15] if(irq::line#10!=RASTER_LINES) goto irq::@3 -- vbuz1_neq_vbuc1_then_la1 
  ldz #RASTER_LINES
  cpz.z line
  beq !__b3+
  jmp __b3
!__b3:
  // [16] phi from irq::@2 to irq::@4 [phi:irq::@2->irq::@4]
  // irq::@4
  // [17] callexecute *songPlay  -- call__deref_pprc1 
  // play music
  jsr songPlay
  // irq::@1
  // [18] irq::sin_col#0 = sin_idx -- vbuyy=vbuz1 
  // Set up colors behind logo, scroll and greets
  ldy.z sin_idx
  // [19] phi from irq::@1 to irq::@17 [phi:irq::@1->irq::@17]
  // [19] phi irq::sin_col#2 = irq::sin_col#0 [phi:irq::@1->irq::@17#0] -- register_copy 
  // [19] phi irq::i#2 = 0 [phi:irq::@1->irq::@17#1] -- vbuxx=vbuc1 
  ldx #0
  // irq::@17
__b17:
  // [20] if(irq::i#2<$28) goto irq::@18 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcs !__b18+
  jmp __b18
!__b18:
  // [21] phi from irq::@17 to irq::@19 [phi:irq::@17->irq::@19]
  // [21] phi irq::l#2 = 0 [phi:irq::@17->irq::@19#0] -- vbuxx=vbuc1 
  ldx #0
// Set all raster bars to black
  // irq::@19
__b19:
  // [22] if(irq::l#2!=RASTER_LINES) goto irq::@20 -- vbuxx_neq_vbuc1_then_la1 
  cpx #RASTER_LINES
  beq !__b20+
  jmp __b20
!__b20:
  // irq::@21
  // [23] irq::sin_bar#0 = sin_idx -- vbuz1=vbuz2 
  // Big block of bars (16)
  lda.z sin_idx
  sta.z sin_bar
  // [24] phi from irq::@21 to irq::@22 [phi:irq::@21->irq::@22]
  // [24] phi irq::sin_bar#2 = irq::sin_bar#0 [phi:irq::@21->irq::@22#0] -- register_copy 
  // [24] phi irq::barcnt#2 = 0 [phi:irq::@21->irq::@22#1] -- vbuz1=vbuc1 
  ldz #0
  stz.z barcnt
  // irq::@22
__b22:
  // [25] if(irq::barcnt#2<$10) goto irq::@23 -- vbuz1_lt_vbuc1_then_la1 
  lda.z barcnt
  cmp #$10
  bcc __b23
  // [26] phi from irq::@22 to irq::@29 [phi:irq::@22->irq::@29]
  // [26] phi irq::i3#2 = 0 [phi:irq::@22->irq::@29#0] -- vbuxx=vbuc1 
  ldx #0
// Produce dark area behind text
  // irq::@29
__b29:
  // [27] if(irq::i3#2<$13) goto irq::@30 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$13
  bcc __b30
  // irq::@31
  // [28] irq::greet_offset#0 = greet_idx << 4 -- vbuyy=vbuz1_rol_4 
  // Set up greetings    
  lda.z greet_idx
  asl
  asl
  asl
  asl
  tay
  // [29] phi from irq::@31 to irq::@32 [phi:irq::@31->irq::@32]
  // [29] phi irq::greet_offset#2 = irq::greet_offset#0 [phi:irq::@31->irq::@32#0] -- register_copy 
  // [29] phi irq::i4#2 = 0 [phi:irq::@31->irq::@32#1] -- vbuxx=vbuc1 
  ldx #0
  // irq::@32
__b32:
  // [30] if(irq::i4#2<$10) goto irq::@33 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$10
  bcc __b33
  // irq::@34
  // [31] scroll_soft = -- scroll_soft -- vbuz1=_dec_vbuz1 
  dec.z scroll_soft
  // [32] if(scroll_soft!=$ff) goto irq::@return -- vbuz1_neq_vbuc1_then_la1 
  ldz #$ff
  cpz.z scroll_soft
  bne __breturn
  // irq::@35
  // [33] scroll_soft = 7 -- vbuz1=vbuc1 
  ldz #7
  stz.z scroll_soft
  // [34] phi from irq::@35 to irq::@36 [phi:irq::@35->irq::@36]
  // [34] phi irq::i5#2 = 0 [phi:irq::@35->irq::@36#0] -- vbuxx=vbuc1 
  ldx #0
// Move scroll on screen
  // irq::@36
__b36:
  // [35] if(irq::i5#2<$27) goto irq::@37 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$27
  bcc __b37
  // irq::@38
  // [36] irq::nxt#0 = *scroll_ptr -- vbuaa=_deref_pbuz1 
  // Show next char
  ldy #0
  lda (scroll_ptr),y
  // [37] scroll_ptr = ++ scroll_ptr -- pbuz1=_inc_pbuz1 
  inw.z scroll_ptr
  // [38] if(irq::nxt#0!=0) goto irq::@40 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b40
  // irq::@39
  // [39] scroll_ptr = SCROLL_TEXT -- pbuz1=pbuc1 
  lda #<SCROLL_TEXT
  sta.z scroll_ptr
  lda #>SCROLL_TEXT
  sta.z scroll_ptr+1
  // [40] irq::nxt#1 = *scroll_ptr -- vbuaa=_deref_pbuz1 
  lda (scroll_ptr),y
  // [41] phi from irq::@38 irq::@39 to irq::@40 [phi:irq::@38/irq::@39->irq::@40]
  // [41] phi irq::nxt#2 = irq::nxt#0 [phi:irq::@38/irq::@39->irq::@40#0] -- register_copy 
  // irq::@40
__b40:
  // [42] irq::$33 = irq::nxt#2 & $bf -- vbuaa=vbuaa_band_vbuc1 
  and #$bf
  // [43] *(DEFAULT_SCREEN+SCROLL_ROW*$28+$27) = irq::$33 -- _deref_pbuc1=vbuaa 
  sta DEFAULT_SCREEN+SCROLL_ROW*$28+$27
  // irq::@return
__breturn:
  // [44] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
  plz
  ply
  plx
  pla
  rti
  // irq::@37
__b37:
  // [45] (DEFAULT_SCREEN+SCROLL_ROW*$28)[irq::i5#2] = (DEFAULT_SCREEN+SCROLL_ROW*$28+1)[irq::i5#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda DEFAULT_SCREEN+SCROLL_ROW*$28+1,x
  sta DEFAULT_SCREEN+SCROLL_ROW*$28,x
  // [46] irq::i5#1 = ++ irq::i5#2 -- vbuxx=_inc_vbuxx 
  inx
  // [34] phi from irq::@37 to irq::@36 [phi:irq::@37->irq::@36]
  // [34] phi irq::i5#2 = irq::i5#1 [phi:irq::@37->irq::@36#0] -- register_copy 
  jmp __b36
  // irq::@33
__b33:
  // [47] irq::$29 = GREETING[irq::greet_offset#2] & $bf -- vbuaa=pbuc1_derefidx_vbuyy_band_vbuc2 
  lda #$bf
  and GREETING,y
  // [48] (DEFAULT_SCREEN+GREET_ROW*$28+$d)[irq::i4#2] = irq::$29 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta DEFAULT_SCREEN+GREET_ROW*$28+$d,x
  // [49] irq::greet_offset#1 = ++ irq::greet_offset#2 -- vbuyy=_inc_vbuyy 
  iny
  // [50] irq::i4#1 = ++ irq::i4#2 -- vbuxx=_inc_vbuxx 
  inx
  // [29] phi from irq::@33 to irq::@32 [phi:irq::@33->irq::@32]
  // [29] phi irq::greet_offset#2 = irq::greet_offset#1 [phi:irq::@33->irq::@32#0] -- register_copy 
  // [29] phi irq::i4#2 = irq::i4#1 [phi:irq::@33->irq::@32#1] -- register_copy 
  jmp __b32
  // irq::@30
__b30:
  // [51] irq::$26 = (rasters+SCROLL_Y)[irq::i3#2] >> 1 -- vbuaa=pbuc1_derefidx_vbuxx_ror_1 
  lda rasters+SCROLL_Y,x
  lsr
  // [52] irq::$27 = irq::$26 & 7 -- vbuaa=vbuaa_band_vbuc1 
  and #7
  // [53] (rasters+SCROLL_Y)[irq::i3#2] = irq::$27 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta rasters+SCROLL_Y,x
  // [54] irq::i3#1 = ++ irq::i3#2 -- vbuxx=_inc_vbuxx 
  inx
  // [26] phi from irq::@30 to irq::@29 [phi:irq::@30->irq::@29]
  // [26] phi irq::i3#2 = irq::i3#1 [phi:irq::@30->irq::@29#0] -- register_copy 
  jmp __b29
  // irq::@23
__b23:
  // [55] irq::idx#0 = SINE[irq::sin_bar#2] -- vbuxx=pbuc1_derefidx_vbuz1 
  ldy.z sin_bar
  ldx SINE,y
  // [56] irq::barcol#0 = irq::barcnt#2 << 4 -- vbuyy=vbuz1_rol_4 
  lda.z barcnt
  asl
  asl
  asl
  asl
  tay
  // [57] phi from irq::@23 to irq::@24 [phi:irq::@23->irq::@24]
  // [57] phi irq::idx#3 = irq::idx#0 [phi:irq::@23->irq::@24#0] -- register_copy 
  // [57] phi irq::barcol#3 = irq::barcol#0 [phi:irq::@23->irq::@24#1] -- register_copy 
  // [57] phi irq::i1#2 = 0 [phi:irq::@23->irq::@24#2] -- vbuzz=vbuc1 
  ldz #0
  // irq::@24
__b24:
  // [58] if(irq::i1#2<$10) goto irq::@25 -- vbuzz_lt_vbuc1_then_la1 
  cpz #$10
  bcc __b25
  // [59] phi from irq::@24 to irq::@26 [phi:irq::@24->irq::@26]
  // [59] phi irq::idx#4 = irq::idx#3 [phi:irq::@24->irq::@26#0] -- register_copy 
  // [59] phi irq::barcol#4 = irq::barcol#3 [phi:irq::@24->irq::@26#1] -- register_copy 
  // [59] phi irq::i2#2 = 0 [phi:irq::@24->irq::@26#2] -- vbuzz=vbuc1 
  ldz #0
  // irq::@26
__b26:
  // [60] if(irq::i2#2<$f) goto irq::@27 -- vbuzz_lt_vbuc1_then_la1 
  cpz #$f
  bcc __b27
  // irq::@28
  // [61] irq::sin_bar#1 = irq::sin_bar#2 + $a -- vbuz1=vbuz1_plus_vbuc1 
  lda #$a
  clc
  adc.z sin_bar
  sta.z sin_bar
  // [62] irq::barcnt#1 = ++ irq::barcnt#2 -- vbuz1=_inc_vbuz1 
  inc.z barcnt
  // [24] phi from irq::@28 to irq::@22 [phi:irq::@28->irq::@22]
  // [24] phi irq::sin_bar#2 = irq::sin_bar#1 [phi:irq::@28->irq::@22#0] -- register_copy 
  // [24] phi irq::barcnt#2 = irq::barcnt#1 [phi:irq::@28->irq::@22#1] -- register_copy 
  jmp __b22
  // irq::@27
__b27:
  // [63] irq::barcol#2 = -- irq::barcol#4 -- vbuyy=_dec_vbuyy 
  dey
  // [64] rasters[irq::idx#4] = irq::barcol#2 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta rasters,x
  // [65] irq::idx#2 = ++ irq::idx#4 -- vbuxx=_inc_vbuxx 
  inx
  // [66] irq::i2#1 = ++ irq::i2#2 -- vbuzz=_inc_vbuzz 
  inz
  // [59] phi from irq::@27 to irq::@26 [phi:irq::@27->irq::@26]
  // [59] phi irq::idx#4 = irq::idx#2 [phi:irq::@27->irq::@26#0] -- register_copy 
  // [59] phi irq::barcol#4 = irq::barcol#2 [phi:irq::@27->irq::@26#1] -- register_copy 
  // [59] phi irq::i2#2 = irq::i2#1 [phi:irq::@27->irq::@26#2] -- register_copy 
  jmp __b26
  // irq::@25
__b25:
  // [67] rasters[irq::idx#3] = irq::barcol#3 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta rasters,x
  // [68] irq::idx#1 = ++ irq::idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [69] irq::barcol#1 = ++ irq::barcol#3 -- vbuyy=_inc_vbuyy 
  iny
  // [70] irq::i1#1 = ++ irq::i1#2 -- vbuzz=_inc_vbuzz 
  inz
  // [57] phi from irq::@25 to irq::@24 [phi:irq::@25->irq::@24]
  // [57] phi irq::idx#3 = irq::idx#1 [phi:irq::@25->irq::@24#0] -- register_copy 
  // [57] phi irq::barcol#3 = irq::barcol#1 [phi:irq::@25->irq::@24#1] -- register_copy 
  // [57] phi irq::i1#2 = irq::i1#1 [phi:irq::@25->irq::@24#2] -- register_copy 
  jmp __b24
  // irq::@20
__b20:
  // [71] rasters[irq::l#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #0
  sta rasters,x
  // [72] irq::l#1 = ++ irq::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [21] phi from irq::@20 to irq::@19 [phi:irq::@20->irq::@19]
  // [21] phi irq::l#2 = irq::l#1 [phi:irq::@20->irq::@19#0] -- register_copy 
  jmp __b19
  // irq::@18
__b18:
  // [73] irq::col1#0 = SINE[irq::sin_col#2] >> 2 -- vbuaa=pbuc1_derefidx_vbuyy_ror_2 
  // Greeting colors
  lda SINE,y
  lsr
  lsr
  // [74] (COLORRAM+GREET_ROW*$28)[irq::i#2] = irq::col1#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+GREET_ROW*$28,x
  // [75] irq::col1#1 = irq::col1#0 >> 1 -- vbuaa=vbuaa_ror_1 
  // Logo colors
  lsr
  // [76] (COLORRAM+LOGO_ROW*$28-1)[irq::i#2] = irq::col1#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+LOGO_ROW*$28-1,x
  // [77] (COLORRAM+LOGO_ROW*$28+1*$28-2)[irq::i#2] = irq::col1#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+LOGO_ROW*$28+1*$28-2,x
  // [78] (COLORRAM+LOGO_ROW*$28+2*$28-3)[irq::i#2] = irq::col1#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+LOGO_ROW*$28+2*$28-3,x
  // [79] (COLORRAM+LOGO_ROW*$28+3*$28-4)[irq::i#2] = irq::col1#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+LOGO_ROW*$28+3*$28-4,x
  // [80] (COLORRAM+LOGO_ROW*$28+4*$28-5)[irq::i#2] = irq::col1#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+LOGO_ROW*$28+4*$28-5,x
  // [81] (COLORRAM+LOGO_ROW*$28+5*$28-6)[irq::i#2] = irq::col1#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta COLORRAM+LOGO_ROW*$28+5*$28-6,x
  // [82] (COLORRAM+SCROLL_ROW*$28)[irq::i#2] = PAL_GREEN[irq::sin_col#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  // Scroll colors
  lda PAL_GREEN,y
  sta COLORRAM+SCROLL_ROW*$28,x
  // [83] irq::sin_col#1 = ++ irq::sin_col#2 -- vbuyy=_inc_vbuyy 
  iny
  // [84] irq::i#1 = ++ irq::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [19] phi from irq::@18 to irq::@17 [phi:irq::@18->irq::@17]
  // [19] phi irq::sin_col#2 = irq::sin_col#1 [phi:irq::@18->irq::@17#0] -- register_copy 
  // [19] phi irq::i#2 = irq::i#1 [phi:irq::@18->irq::@17#1] -- register_copy 
  jmp __b17
  // irq::@3
__b3:
  // [85] irq::col#0 = rasters[irq::line#10] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z line
  lda rasters,y
  // [86] *((char *)VICIII+OFFSET_STRUCT_MOS4569_VICIII_BORDER_COLOR) = irq::col#0 -- _deref_pbuc1=vbuaa 
  sta VICIII+OFFSET_STRUCT_MOS4569_VICIII_BORDER_COLOR
  // [87] *((char *)VICIII+OFFSET_STRUCT_MOS4569_VICIII_BG_COLOR) = irq::col#0 -- _deref_pbuc1=vbuaa 
  sta VICIII+OFFSET_STRUCT_MOS4569_VICIII_BG_COLOR
  // [88] if(irq::line#10<SCROLL_Y) goto irq::@5 -- vbuz1_lt_vbuc1_then_la1 
  tya
  cmp #SCROLL_Y
  bcc __b5
  // irq::@11
  // [89] if(irq::line#10==SCROLL_Y) goto irq::@6 -- vbuz1_eq_vbuc1_then_la1 
  ldz #SCROLL_Y
  cpz.z line
  beq __b6
  // irq::@12
  // [90] if(irq::line#10==SCROLL_Y+SCROLL_BLACKBARS) goto irq::@7 -- vbuz1_eq_vbuc1_then_la1 
  ldz #SCROLL_Y+SCROLL_BLACKBARS
  cpz.z line
  beq __b7
  // irq::@13
  // [91] if(irq::line#10!=SCROLL_Y+SCROLL_BLACKBARS+1) goto irq::@8 -- vbuz1_neq_vbuc1_then_la1 
  ldz #SCROLL_Y+SCROLL_BLACKBARS+1
  cpz.z line
  bne __b8
  // irq::@14
  // [92] irq::zoomval#0 = SINE[greet_zoomx] -- vbuaa=pbuc1_derefidx_vbuz1 
  // if raster position > SCROLL_Y pos do zoom
  ldy.z greet_zoomx
  lda SINE,y
  // [93] greet_zoomx = ++ greet_zoomx -- vbuz1=_inc_vbuz1 
  inc.z greet_zoomx
  // [94] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRXSCL) = irq::zoomval#0 -- _deref_pbuc1=vbuaa 
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRXSCL
  // [95] irq::$10 = irq::zoomval#0 + 1 -- vbuaa=vbuaa_plus_1 
  inc
  // [96] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO) = irq::$10 -- _deref_pbuc1=vbuaa 
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO
  // [97] if(greet_zoomx!=0) goto irq::@8 -- vbuz1_neq_0_then_la1 
  lda.z greet_zoomx
  bne __b8
  // irq::@15
  // [98] greet_idx = ++ greet_idx -- vbuz1=_inc_vbuz1 
  inc.z greet_idx
  // [99] if(greet_idx!=GREET_COUNT) goto irq::@8 -- vbuz1_neq_vbuc1_then_la1 
  ldz #GREET_COUNT
  cpz.z greet_idx
  bne __b8
  // irq::@16
  // [100] greet_idx = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z greet_idx
  // [101] phi from irq::@13 irq::@14 irq::@15 irq::@16 irq::@5 irq::@6 irq::@7 to irq::@8 [phi:irq::@13/irq::@14/irq::@15/irq::@16/irq::@5/irq::@6/irq::@7->irq::@8]
  // [101] phi irq::wobble_idx#7 = irq::wobble_idx#10 [phi:irq::@13/irq::@14/irq::@15/irq::@16/irq::@5/irq::@6/irq::@7->irq::@8#0] -- register_copy 
  // irq::@8
__b8:
  // [102] irq::raster#0 = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) -- vbuaa=_deref_pbuc1 
  // Wait for the next raster line
  lda VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // irq::@9
__b9:
  // [103] if(irq::raster#0==*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)) goto irq::@9 -- vbuaa_eq__deref_pbuc1_then_la1 
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  beq __b9
  // irq::@10
  // [104] irq::line#1 = ++ irq::line#10 -- vbuz1=_inc_vbuz1 
  inc.z line
  // [14] phi from irq::@10 to irq::@2 [phi:irq::@10->irq::@2]
  // [14] phi irq::wobble_idx#10 = irq::wobble_idx#7 [phi:irq::@10->irq::@2#0] -- register_copy 
  // [14] phi irq::line#10 = irq::line#1 [phi:irq::@10->irq::@2#1] -- register_copy 
  jmp __b2
  // irq::@7
__b7:
  // [105] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO) = $50 -- _deref_pbuc1=vbuc2 
  // if raster position > SCROLL_Y pos do nozoom
  // default value
  ldz #$50
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO
  jmp __b8
  // irq::@6
__b6:
  // [106] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO) = $50 -- _deref_pbuc1=vbuc2 
  // if raster position = SCROLL_Y pos do scroll
  // no wobbling from this point
  ldz #$50
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO
  // [107] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2) = scroll_soft -- _deref_pbuc1=vbuz1 
  // set softscroll
  lda.z scroll_soft
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2
  jmp __b8
  // irq::@5
__b5:
  // [108] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO) = SINE[irq::wobble_idx#10] -- _deref_pbuc1=pbuc2_derefidx_vbuxx 
  // if raster position < SCROLL_Y pos do wobble Logo!
  lda SINE,x
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO
  // [109] irq::wobble_idx#1 = ++ irq::wobble_idx#10 -- vbuxx=_inc_vbuxx 
  inx
  // [110] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRXSCL) = $66 -- _deref_pbuc1=vbuc2 
  // No zooming
  ldz #$66
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRXSCL
  jmp __b8
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] sin_idx = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z sin_idx
  // [2] scroll_soft = 7 -- vbuz1=vbuc1 
  ldz #7
  stz.z scroll_soft
  // [3] scroll_ptr = SCROLL_TEXT -- pbuz1=pbuc1 
  lda #<SCROLL_TEXT
  sta.z scroll_ptr
  lda #>SCROLL_TEXT
  sta.z scroll_ptr+1
  // [4] greet_zoomx = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z greet_zoomx
  // [5] greet_idx = 0 -- vbuz1=vbuc1 
  stz.z greet_idx
  // [6] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [7] call main
  jsr main
  // __start::@return
  // [8] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
  // A MEGA logo
  MEGA_LOGO: .byte $20, $20, $20, $20, $20, $cf, $cf, $cf, $20, $cf, $cf, $20, $20, $cf, $cf, $cf, $20, $20, $cf, $cf, $cf, $20, $20, $20, $cf, $cf, $cf, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $cf, $cf, $20, $cf, $cf, $20, $cf, $20, $cf, $20, $20, $20, $cf, $cf, $20, $20, $20, $20, $cf, $cf, $20, $20, $20, $cf, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $cf, $cf, $20, $20, $cf, $20, $cf, $cf, $cf, $cf, $cf, $20, $cf, $cf, $20, $cf, $cf, $cf, $cf, $cf, $20, $20, $20, $cf, $cf, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $cf, $cf, $cf, $20, $20, $20, $cf, $cf, $cf, $20, $20, $20, $20, $cf, $20, $20, $20, $cf, $cf, $cf, $20, $cf, $cf, $cf, $cf, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $20, $cf, $20, $20, $20, $20, $cf, $cf, $20, $cf, $cf, $cf, $20, $20, $cf, $cf, $cf, $20, $20, $cf, $20, $20, $20, $cf
.segment Data
  // Greetings
  GREETING: .text "   DOUBLEFLASH        ADTBM          SY2002          TAYGER         SERIOUSLY   LIBI IN PARADIZE       LGB          BLUEWAYSW        SAUSAGE       BIT SHIFTER     INDIOCOLIFA     GRUMPYNINJA      0-LIMITS         CHEVERON     DR. COMMODORE "
  .byte 0
.segment Data
  // Scroll text
  SCROLL_TEXT: .text "    THIS SMALL MEGA65 RASTER INTRO ... WAS MADE BY DEFT IN 2015 ... AND BROUGHT BACK TO LIFE 5 YEARS LATER IN 2020 ... BECAUSE THE MEGA65 HARDWARE CHANGED SO MUCH IN THE PAST 5 YEARS ... UNFORTUNATELY MY ASSEMBLER SKILLS DID NOT SO THIS IS THE FIRST APPROACH TO GET BETTER ... HOPEFULLY DR.MUTTI WILL HAVE TO SCOLD ME LESS ... THE PAST 5 YEARS HAVE BEEN AN UNFORGETTABLE & UNIQUE RIDE ... IF YOU DO WATCH THIS DEMO ON YOUR VERY OWN MEGA65 THERE IS ENOUGH EVIDENCE OF WHAT WE ACTUALLY ACHIEVED ... BELOW ARE THE GREETINGS TO DEAR AND VERY SPECIAL PEOPLE WHO HELPED TO GET THERE ... THANK YOU SO MUCH FOR YOUR SUPPORT AND FOR NOT GIVING UP ... DUAL SID TUNE BY RAYDEN OF ALPHA FLIGHT ... THIS SCROLLY WILL NOW RESTART           *WRAP*                    "
  .byte 0
.segment Data
.pc = $fc0 "SONG"
  // Music at an absolute address
SONG:
.import c64 "DiscoZak_2SID_patched.prg"

.segment Data
.pc = $2c00 "SINE"
  // Sine Values 0-183
SINE:
.fill 256, 91.5 + 91.5*sin(i*2*PI/256)

.segment Data
.pc = $3000 "rasters"
  // Moving Raster Bars
  rasters: .fill RASTER_LINES, 0
.segment Data
.pc = $2d00 "PAL_RED"
  PAL_RED: .byte 0, $f3, $d4, $b5, $a6, $97, $88, $79, $1a, $fa, $eb, $ec, $bd, $be, $af, $ff, $16, $c6, $a7, $88, $49, $5a, $2b, $1c, $ac, $ad, $8e, $8f, $ff, $ff, $ff, $ff, $c6, $77, $48, $29, $e9, $fa, $cb, $cc, $5d, $4e, $2f, $ff, $ff, $ff, $ff, $ff, $57, $18, $f8, $d9, $aa, $8b, $6c, $5d, $ed, $de, $cf, $ff, $ff, $ff, $ff, $ff, $26, $e6, $b7, $a8, $69, $5a, $3b, $3c, $dc, $cd, $ae, $9f, $ff, $ff, $ff, $ff, $65, $16, $17, $f7, $d8, $b9, $9a, $8b, $2c, $d, $fd, $ee, $cf, $ff, $ff, $ff, $64, $15, 6, $e6, $c7, $a8, $99, $8a, $1b, $c, $fc, $fd, $ee, $cf, $ff, $ff, $12, $d2, $d3, $b4, $95, $86, $77, $78, 9, $69, $ea, $fb, $dc, $ad, $ae, $af, $f0, $c1, $c2, $a3, $84, $85, $76, $67, 8, $f8, $e9, $da, $db, $bc, $bd, $ae, $40, $11, $12, $f2, $e3, $d4, $c5, $c6, $47, $38, $39, $2a, $1b, $c, $d, $ed, 0, 0, $f0, $d1, $c2, $b3, $a4, $95, $36, $27, $28, $29, $f9, $ea, $eb, $ec, $70, $41, $22, $23, $f3, $f4, $e5, $e6, $77, $78, $69, $7a, $3b, $3c, $3d, $3e, $a1, $82, $63, $54, $35, $26, 7, 8, $98, $99, $8a, $7b, $5c, $5d, $3e, $3f, $33, 4, $d4, $d5, $a6, $a7, $88, $89, $1a, $ab, $fb, $ec, $cd, $be, $af, $ff, $b4, $85, $56, $47, $18, 9, $f9, $ea, $7b, $7c, $5d, $5e, $2f, $ef, $ff, $ff, 6, $d6, $a7, $98, $59, $4a, $2b, $2c, $bc, $ad, $8e, $8f, $ff, $ff, $ff, $ff
.segment Data
.pc = $2e00 "PAL_GREEN"
  PAL_GREEN: .byte 0, $e3, $c4, $b5, $96, $87, $78, $79, $a, $fa, $eb, $dc, $bd, $ae, $af, $ff, $e2, $b3, $a4, $85, $76, $67, $48, $49, $d9, $da, $bb, $bc, $8d, $8e, $7f, $ff, $42, 3, 4, $e4, $d5, $c6, $b7, $a8, $39, $3a, $1b, $2c, $fc, $fd, $de, $df, $61, $32, $13, 4, $e4, $e5, $d6, $d7, $78, $59, $4a, $4b, $2c, $1d, $e, $fe, $e0, $b1, $a2, $93, $74, $75, $56, $57, $e7, $d8, $79, $ca, $ab, $9c, $9d, $8e, $f0, $d1, $c2, $a3, $84, $85, $76, $77, 8, 9, $f9, $fa, $db, $cc, $bd, $ae, $61, $22, $23, $14, $f4, $e5, $d6, $c7, $58, $59, $3a, $3b, $1c, $d, $fd, $fe, $92, $53, $44, $35, $16, $f6, $e7, $e8, $79, $6a, $5b, $4c, $2d, $3e, $1f, $ef, $53, $14, 5, $e5, $c6, $b7, $a8, $99, $2a, $2b, $c, $d, $dd, $ce, $cf, $ff, $f3, $b4, $95, $86, $57, $38, $29, $1a, $ba, $ab, $9c, $8d, $6e, $5f, $ff, $ff, $95, $56, $27, $18, $e8, $d9, $ca, $bb, $4c, $3d, $2e, $1f, $ef, $ff, $ff, $ff, $c5, $86, $57, $38, $19, $a, $ea, $db, $6c, $5d, $3e, $3f, $ef, $ff, $ff, $ff, $65, $26, 7, $e7, $c8, $b9, $9a, $9b, $2c, $1d, $fd, $fe, $cf, $ff, $ff, $ff, $b4, $75, $56, $37, $28, $19, $e9, $ea, $7b, $6c, $5d, $4e, $2f, $ff, $ff, $ff, $c3, $94, $75, $56, $47, $38, $19, $1a, $aa, $ab, $7c, $7d, $5e, $4f, $ff, $ff, $e2, $a3, $94, $85, $76, $67, $38, $49, $d9, $ca, $ab, $bc, $7d, $7e, $6f, $ff
.segment Data
.pc = $2f00 "PAL_BLUE"
  PAL_BLUE: .byte 0, $f3, $d4, $b5, $a6, $97, $88, $79, $1a, $fa, $eb, $ec, $bd, $be, $af, $ff, 0, 0, 0, 0, $c0, $b1, $a2, $a3, $34, $35, $26, $27, $f7, $f8, $f9, $ea, 0, 0, $30, $11, $22, $13, $14, 5, $b5, $96, $97, $98, $79, $6a, $5b, $4c, $81, $42, $43, $34, 5, 6, $f6, $f7, $78, $69, $5a, $5b, $4c, $3d, $1e, $f, $17, $c7, $a8, $89, $5a, $5b, $3c, $1d, $ad, $9e, $7f, $ff, $ff, $ff, $ff, $ff, $78, 9, $e9, $ca, $ab, $7c, $5d, $5e, $de, $cf, $ff, $ff, $ff, $ff, $ff, $ff, $59, $a, $ca, $bb, $8c, $6d, $3e, $2f, $bf, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $49, $f9, $da, $ab, $7c, $5d, $2e, $2f, $af, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $48, $d8, $b9, $aa, $7b, $5c, $2d, $2e, $be, $9f, $ff, $ff, $ff, $ff, $ff, $ff, 7, $97, $88, $69, $4a, $2b, $1c, $2d, $9d, $7e, $6f, $ff, $ff, $ff, $ff, $ff, $81, $62, $53, $44, 5, 6, $f6, $e7, $78, $69, $5a, $5b, $3c, $2d, $2e, $1f, 0, 0, 0, 0, $b0, $b1, $a2, $b3, $44, $35, $36, $37, 8, $f8, $a, $b, 0, 0, 0, 0, 0, $70, $61, $62, $f2, $e3, $d4, $c5, $b6, $b7, $b8, $99, 0, 0, 0, 0, 0, 0, $f0, $f1, $82, $83, $84, $85, $66, $57, $58, $59, 0, 0, 0, 0, 0, $70, $61, $62, $e2, $e3, $d4, $d5, $b6, $a7, $b8, $a9, 0, 0, 0, 0, $a0, $b1, $a2, $a3, $44, $35, $26, $37, $f7, $19, $f9, $fa

