  // Commodore 64 PRG executable file
.file [name="processor-port-test.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the functionality of the C64 processor port ($00/$01)
// Tests by setting the value of the processor port - and then printing out values of $00/$01/$a000/$d000/$e000
  // Global constants and variables

    // constants
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in all three areas 0xA000, 0xD000, 0xE000
  .label PROCPORT_RAM_ALL = 0
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  /// RAM in 0xA000, 0xE000 CHAR ROM in 0xD000
  .label PROCPORT_RAM_CHARROM = 1
  /// RAM in 0xA000, I/O in 0xD000, KERNEL in 0xE000
  .label PROCPORT_KERNEL_IO = 6
  /// BASIC in 0xA000, I/O in 0xD000, KERNEL in 0xE000
  .label PROCPORT_BASIC_KERNEL_IO = 7
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  .label BASIC_ROM = $a000
  .label KERNAL_ROM = $e000
  .label IO_RAM = $d000
  .label SCREEN = $400
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp(4) char *str)
print_str: {

    // constants

    // variables

  .label str = 6
    // [68] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [68] phi print_char_cursor#1 = print_char_cursor#124 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [68] phi print_str::str#10 = print_str::str#13 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [69] if(0!=*print_str::str#10) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [70] return 
  rts
  // print_str::@2
__b2:
  // [71] print_char::ch#0 = *print_str::str#10 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [72] call print_char
  // [126] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [126] phi print_char_cursor#66 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [126] phi print_char::ch#3 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [73] print_str::str#0 = ++ print_str::str#10 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [75] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [75] phi print_line_cursor#35 = print_line_cursor#69 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [76] print_line_cursor#0 = print_line_cursor#35 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [77] if(print_line_cursor#0<print_char_cursor#118) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [78] return 
  rts
}

    // code segment
.segment Code
  // print_uchar
// Print a char as HEX
// void print_uchar(__register(X) char b)
print_uchar: {

    // constants

    // variables

    // [131] print_uchar::$0 = print_uchar::b#8 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [132] print_char::ch#1 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [133] call print_char
// Table of hexadecimal digits
  // [126] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [126] phi print_char_cursor#66 = print_char_cursor#1 [phi:print_uchar->print_char#0] -- register_copy 
  // [126] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [134] print_uchar::$2 = print_uchar::b#8 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [135] print_char::ch#2 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [136] call print_char
  // [126] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [126] phi print_char_cursor#66 = print_char_cursor#67 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [126] phi print_char::ch#3 = print_char::ch#2 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [137] return 
  rts
}

    // code segment
.segment Code
  // print_char
// Print a single char
// void print_char(__register(A) char ch)
print_char: {

    // constants

    // variables

    // [127] *print_char_cursor#66 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [128] print_char_cursor#67 = ++ print_char_cursor#66 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [129] return 
  rts
}

    // code segment
.segment Code
  // print_cls
// Clear the screen. Also resets current line/char cursor.
// void print_cls()
print_cls: {

    // constants

    // variables

    // [65] call memset
  // [120] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [66] return 
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $3e8
  .label str = print_screen
  .label end = str+num

    // variables

  .label dst = 6
    // [121] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [121] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [122] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [123] return 
  rts
  // memset::@2
__b2:
  // [124] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [125] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [121] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [121] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  // Avoid interrupts
  sei
  // [1] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // Write recognizable values into memory
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [2] *PROCPORT = PROCPORT_RAM_ALL -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_ALL
  sta.z PROCPORT
  // [3] *BASIC_ROM = $a0 -- _deref_pbuc1=vbuc2 
  lda #$a0
  sta BASIC_ROM
  // [4] *KERNAL_ROM = $e0 -- _deref_pbuc1=vbuc2 
  lda #$e0
  sta KERNAL_ROM
  // [5] *IO_RAM = $d0 -- _deref_pbuc1=vbuc2 
  lda #$d0
  sta IO_RAM
  // [6] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [7] *PROCPORT = PROCPORT_BASIC_KERNEL_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_BASIC_KERNEL_IO
  sta.z PROCPORT
  // [8] *IO_RAM = $dd -- _deref_pbuc1=vbuc2 
  lda #$dd
  sta IO_RAM
  // [9] call print_cls
  // [64] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [10] phi from main to main::@2 [phi:main->main::@2]
  // main::@2
  // [11] call print_str
  // [67] phi from main::@2 to print_str [phi:main::@2->print_str]
  // [67] phi print_char_cursor#124 = print_screen#0 [phi:main::@2->print_str#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [67] phi print_str::str#13 = main::str [phi:main::@2->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [12] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [13] call print_ln
  // [74] phi from main::@3 to print_ln [phi:main::@3->print_ln]
  // [74] phi print_char_cursor#118 = print_char_cursor#1 [phi:main::@3->print_ln#0] -- register_copy 
  // [74] phi print_line_cursor#69 = print_screen#0 [phi:main::@3->print_ln#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  jsr print_ln
  // [14] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [15] call testProcport
  // [79] phi from main::@4 to testProcport [phi:main::@4->testProcport]
  // [79] phi testProcport::ddr2#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@4->testProcport#0] -- vbuz1=vbuc1 
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = PROCPORT_RAM_ALL [phi:main::@4->testProcport#1] -- vbuz1=vbuc1 
  lda #PROCPORT_RAM_ALL
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@4->testProcport#2] -- vbuxx=vbuc1 
  ldx #PROCPORT_DDR_MEMORY_MASK
  jsr testProcport
  // [16] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [17] call testProcport
  // [79] phi from main::@5 to testProcport [phi:main::@5->testProcport]
  // [79] phi testProcport::ddr2#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@5->testProcport#0] -- vbuz1=vbuc1 
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = PROCPORT_RAM_IO [phi:main::@5->testProcport#1] -- vbuz1=vbuc1 
  lda #PROCPORT_RAM_IO
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@5->testProcport#2] -- vbuxx=vbuc1 
  ldx #PROCPORT_DDR_MEMORY_MASK
  jsr testProcport
  // [18] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [19] call testProcport
  // [79] phi from main::@6 to testProcport [phi:main::@6->testProcport]
  // [79] phi testProcport::ddr2#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@6->testProcport#0] -- vbuz1=vbuc1 
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = PROCPORT_RAM_CHARROM [phi:main::@6->testProcport#1] -- vbuz1=vbuc1 
  lda #PROCPORT_RAM_CHARROM
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@6->testProcport#2] -- vbuxx=vbuc1 
  ldx #PROCPORT_DDR_MEMORY_MASK
  jsr testProcport
  // [20] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [21] call testProcport
  // [79] phi from main::@7 to testProcport [phi:main::@7->testProcport]
  // [79] phi testProcport::ddr2#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@7->testProcport#0] -- vbuz1=vbuc1 
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = PROCPORT_KERNEL_IO [phi:main::@7->testProcport#1] -- vbuz1=vbuc1 
  lda #PROCPORT_KERNEL_IO
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@7->testProcport#2] -- vbuxx=vbuc1 
  ldx #PROCPORT_DDR_MEMORY_MASK
  jsr testProcport
  // [22] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [23] call testProcport
  // [79] phi from main::@8 to testProcport [phi:main::@8->testProcport]
  // [79] phi testProcport::ddr2#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@8->testProcport#0] -- vbuz1=vbuc1 
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = PROCPORT_BASIC_KERNEL_IO [phi:main::@8->testProcport#1] -- vbuz1=vbuc1 
  lda #PROCPORT_BASIC_KERNEL_IO
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = PROCPORT_DDR_MEMORY_MASK [phi:main::@8->testProcport#2] -- vbuxx=vbuc1 
  ldx #PROCPORT_DDR_MEMORY_MASK
  jsr testProcport
  // [24] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [25] call testProcport
  // [79] phi from main::@9 to testProcport [phi:main::@9->testProcport]
  // [79] phi testProcport::ddr2#23 = 0 [phi:main::@9->testProcport#0] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = 0 [phi:main::@9->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = 0 [phi:main::@9->testProcport#2] -- vbuxx=vbuc1 
  tax
  jsr testProcport
  // [26] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [27] call testProcport
  // [79] phi from main::@10 to testProcport [phi:main::@10->testProcport]
  // [79] phi testProcport::ddr2#23 = 0 [phi:main::@10->testProcport#0] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = 0 [phi:main::@10->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@10->testProcport#2] -- vbuxx=vbuc1 
  ldx #$ff
  jsr testProcport
  // [28] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [29] call testProcport
  // [79] phi from main::@11 to testProcport [phi:main::@11->testProcport]
  // [79] phi testProcport::ddr2#23 = 0 [phi:main::@11->testProcport#0] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $ff [phi:main::@11->testProcport#1] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@11->testProcport#2] -- vbuxx=vbuc1 
  tax
  jsr testProcport
  // [30] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // main::@12
  // [31] call testProcport
  // [79] phi from main::@12 to testProcport [phi:main::@12->testProcport]
  // [79] phi testProcport::ddr2#23 = $ff [phi:main::@12->testProcport#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = 0 [phi:main::@12->testProcport#1] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@12->testProcport#2] -- vbuxx=vbuc1 
  ldx #$ff
  jsr testProcport
  // [32] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [33] call testProcport
  // [79] phi from main::@13 to testProcport [phi:main::@13->testProcport]
  // [79] phi testProcport::ddr2#23 = $ff [phi:main::@13->testProcport#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $55 [phi:main::@13->testProcport#1] -- vbuz1=vbuc1 
  lda #$55
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@13->testProcport#2] -- vbuxx=vbuc1 
  ldx #$ff
  jsr testProcport
  // [34] phi from main::@13 to main::@14 [phi:main::@13->main::@14]
  // main::@14
  // [35] call testProcport
  // [79] phi from main::@14 to testProcport [phi:main::@14->testProcport]
  // [79] phi testProcport::ddr2#23 = $ff [phi:main::@14->testProcport#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $aa [phi:main::@14->testProcport#1] -- vbuz1=vbuc1 
  lda #$aa
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@14->testProcport#2] -- vbuxx=vbuc1 
  ldx #$ff
  jsr testProcport
  // [36] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [37] call testProcport
  // [79] phi from main::@15 to testProcport [phi:main::@15->testProcport]
  // [79] phi testProcport::ddr2#23 = $ff [phi:main::@15->testProcport#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $ff [phi:main::@15->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@15->testProcport#2] -- vbuxx=vbuc1 
  tax
  jsr testProcport
  // [38] phi from main::@15 to main::@16 [phi:main::@15->main::@16]
  // main::@16
  // [39] call testProcport
  // [79] phi from main::@16 to testProcport [phi:main::@16->testProcport]
  // [79] phi testProcport::ddr2#23 = $55 [phi:main::@16->testProcport#0] -- vbuz1=vbuc1 
  lda #$55
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = 0 [phi:main::@16->testProcport#1] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $55 [phi:main::@16->testProcport#2] -- vbuxx=vbuc1 
  ldx #$55
  jsr testProcport
  // [40] phi from main::@16 to main::@17 [phi:main::@16->main::@17]
  // main::@17
  // [41] call testProcport
  // [79] phi from main::@17 to testProcport [phi:main::@17->testProcport]
  // [79] phi testProcport::ddr2#23 = $55 [phi:main::@17->testProcport#0] -- vbuz1=vbuc1 
  lda #$55
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $55 [phi:main::@17->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $55 [phi:main::@17->testProcport#2] -- vbuxx=vbuc1 
  tax
  jsr testProcport
  // [42] phi from main::@17 to main::@18 [phi:main::@17->main::@18]
  // main::@18
  // [43] call testProcport
  // [79] phi from main::@18 to testProcport [phi:main::@18->testProcport]
  // [79] phi testProcport::ddr2#23 = $55 [phi:main::@18->testProcport#0] -- vbuz1=vbuc1 
  lda #$55
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $ff [phi:main::@18->testProcport#1] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $55 [phi:main::@18->testProcport#2] -- vbuxx=vbuc1 
  ldx #$55
  jsr testProcport
  // [44] phi from main::@18 to main::@19 [phi:main::@18->main::@19]
  // main::@19
  // [45] call testProcport
  // [79] phi from main::@19 to testProcport [phi:main::@19->testProcport]
  // [79] phi testProcport::ddr2#23 = $aa [phi:main::@19->testProcport#0] -- vbuz1=vbuc1 
  lda #$aa
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = 0 [phi:main::@19->testProcport#1] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $aa [phi:main::@19->testProcport#2] -- vbuxx=vbuc1 
  ldx #$aa
  jsr testProcport
  // [46] phi from main::@19 to main::@20 [phi:main::@19->main::@20]
  // main::@20
  // [47] call testProcport
  // [79] phi from main::@20 to testProcport [phi:main::@20->testProcport]
  // [79] phi testProcport::ddr2#23 = $aa [phi:main::@20->testProcport#0] -- vbuz1=vbuc1 
  lda #$aa
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $ff [phi:main::@20->testProcport#1] -- vbuz1=vbuc1 
  lda #$ff
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $aa [phi:main::@20->testProcport#2] -- vbuxx=vbuc1 
  ldx #$aa
  jsr testProcport
  // [48] phi from main::@20 to main::@21 [phi:main::@20->main::@21]
  // main::@21
  // [49] call testProcport
  // [79] phi from main::@21 to testProcport [phi:main::@21->testProcport]
  // [79] phi testProcport::ddr2#23 = $aa [phi:main::@21->testProcport#0] -- vbuz1=vbuc1 
  lda #$aa
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $aa [phi:main::@21->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $aa [phi:main::@21->testProcport#2] -- vbuxx=vbuc1 
  tax
  jsr testProcport
  // [50] phi from main::@21 to main::@22 [phi:main::@21->main::@22]
  // main::@22
  // [51] call testProcport
  // [79] phi from main::@22 to testProcport [phi:main::@22->testProcport]
  // [79] phi testProcport::ddr2#23 = 0 [phi:main::@22->testProcport#0] -- vbuz1=vbuc1 
  lda #0
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $d0 [phi:main::@22->testProcport#1] -- vbuz1=vbuc1 
  lda #$d0
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@22->testProcport#2] -- vbuxx=vbuc1 
  ldx #$ff
  jsr testProcport
  // [52] phi from main::@22 to main::@23 [phi:main::@22->main::@23]
  // main::@23
  // [53] call testProcport
  // [79] phi from main::@23 to testProcport [phi:main::@23->testProcport]
  // [79] phi testProcport::ddr2#23 = $55 [phi:main::@23->testProcport#0] -- vbuz1=vbuc1 
  lda #$55
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $55 [phi:main::@23->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $ff [phi:main::@23->testProcport#2] -- vbuxx=vbuc1 
  ldx #$ff
  jsr testProcport
  // [54] phi from main::@23 to main::@24 [phi:main::@23->main::@24]
  // main::@24
  // [55] call testProcport
  // [79] phi from main::@24 to testProcport [phi:main::@24->testProcport]
  // [79] phi testProcport::ddr2#23 = $15 [phi:main::@24->testProcport#0] -- vbuz1=vbuc1 
  lda #$15
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $15 [phi:main::@24->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $17 [phi:main::@24->testProcport#2] -- vbuxx=vbuc1 
  ldx #$17
  jsr testProcport
  // [56] phi from main::@24 to main::@25 [phi:main::@24->main::@25]
  // main::@25
  // [57] call testProcport
  // [79] phi from main::@25 to testProcport [phi:main::@25->testProcport]
  // [79] phi testProcport::ddr2#23 = $17 [phi:main::@25->testProcport#0] -- vbuz1=vbuc1 
  lda #$17
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $15 [phi:main::@25->testProcport#1] -- vbuz1=vbuc1 
  lda #$15
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $17 [phi:main::@25->testProcport#2] -- vbuxx=vbuc1 
  ldx #$17
  jsr testProcport
  // [58] phi from main::@25 to main::@26 [phi:main::@25->main::@26]
  // main::@26
  // [59] call testProcport
  // [79] phi from main::@26 to testProcport [phi:main::@26->testProcport]
  // [79] phi testProcport::ddr2#23 = $17 [phi:main::@26->testProcport#0] -- vbuz1=vbuc1 
  lda #$17
  sta.z testProcport.ddr2
  // [79] phi testProcport::port#23 = $17 [phi:main::@26->testProcport#1] -- vbuz1=vbuc1 
  sta.z testProcport.port
  // [79] phi testProcport::ddr#23 = $17 [phi:main::@26->testProcport#2] -- vbuxx=vbuc1 
  tax
  jsr testProcport
  // main::@27
  // asm { cli  }
  // Enable interrupts
  cli
  // [61] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // Return to normal settings
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [62] *PROCPORT = PROCPORT_BASIC_KERNEL_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_BASIC_KERNEL_IO
  sta.z PROCPORT
  // main::@1
__b1:
  // [63] *(SCREEN+$3e7) = ++ *(SCREEN+$3e7) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$3e7
  jmp __b1
.segment Data
  str: .text "ddr port ddr2 $00 $01 $a000 $d000 $e000"
  .byte 0
}

    // code segment
.segment Code
  // testProcport
// void testProcport(__register(X) char ddr, __zp(8) char port, __zp(9) char ddr2)
testProcport: {

    // constants

    // variables

  .label port = 8
  .label ddr2 = 9
    // [80] *PROCPORT_DDR = $ff -- _deref_pbuc1=vbuc2 
  lda #$ff
  sta.z PROCPORT_DDR
  // [81] *PROCPORT = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta.z PROCPORT
  // [82] *PROCPORT_DDR = testProcport::ddr#23 -- _deref_pbuc1=vbuxx 
  stx.z PROCPORT_DDR
  // [83] *PROCPORT = testProcport::port#23 -- _deref_pbuc1=vbuz1 
  lda.z port
  sta.z PROCPORT
  // [84] *PROCPORT_DDR = testProcport::ddr2#23 -- _deref_pbuc1=vbuz1 
  lda.z ddr2
  sta.z PROCPORT_DDR
  // [85] print_char_cursor#126 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [86] call print_str
  // [67] phi from testProcport to print_str [phi:testProcport->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#126 [phi:testProcport->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str [phi:testProcport->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@1
  // [87] print_uchar::b#0 = testProcport::ddr#23
  // [88] call print_uchar
  // [130] phi from testProcport::@1 to print_uchar [phi:testProcport::@1->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#0 [phi:testProcport::@1->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [89] phi from testProcport::@1 to testProcport::@2 [phi:testProcport::@1->testProcport::@2]
  // testProcport::@2
  // [90] call print_str
  // [67] phi from testProcport::@2 to print_str [phi:testProcport::@2->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@2->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str1 [phi:testProcport::@2->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@3
  // [91] print_uchar::b#1 = testProcport::port#23 -- vbuxx=vbuz1 
  ldx.z port
  // [92] call print_uchar
  // [130] phi from testProcport::@3 to print_uchar [phi:testProcport::@3->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#1 [phi:testProcport::@3->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [93] phi from testProcport::@3 to testProcport::@4 [phi:testProcport::@3->testProcport::@4]
  // testProcport::@4
  // [94] call print_str
  // [67] phi from testProcport::@4 to print_str [phi:testProcport::@4->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@4->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str1 [phi:testProcport::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@5
  // [95] print_uchar::b#2 = testProcport::ddr2#23 -- vbuxx=vbuz1 
  ldx.z ddr2
  // [96] call print_uchar
  // [130] phi from testProcport::@5 to print_uchar [phi:testProcport::@5->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#2 [phi:testProcport::@5->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [97] phi from testProcport::@5 to testProcport::@6 [phi:testProcport::@5->testProcport::@6]
  // testProcport::@6
  // [98] call print_str
  // [67] phi from testProcport::@6 to print_str [phi:testProcport::@6->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@6->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str3 [phi:testProcport::@6->print_str#1] -- pbuz1=pbuc1 
  lda #<str3
  sta.z print_str.str
  lda #>str3
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@7
  // [99] print_uchar::b#3 = *PROCPORT_DDR -- vbuxx=_deref_pbuc1 
  ldx.z PROCPORT_DDR
  // [100] call print_uchar
  // [130] phi from testProcport::@7 to print_uchar [phi:testProcport::@7->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#3 [phi:testProcport::@7->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [101] phi from testProcport::@7 to testProcport::@8 [phi:testProcport::@7->testProcport::@8]
  // testProcport::@8
  // [102] call print_str
  // [67] phi from testProcport::@8 to print_str [phi:testProcport::@8->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@8->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str3 [phi:testProcport::@8->print_str#1] -- pbuz1=pbuc1 
  lda #<str3
  sta.z print_str.str
  lda #>str3
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@9
  // [103] print_uchar::b#4 = *PROCPORT -- vbuxx=_deref_pbuc1 
  ldx.z PROCPORT
  // [104] call print_uchar
  // [130] phi from testProcport::@9 to print_uchar [phi:testProcport::@9->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#4 [phi:testProcport::@9->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [105] phi from testProcport::@9 to testProcport::@10 [phi:testProcport::@9->testProcport::@10]
  // testProcport::@10
  // [106] call print_str
  // [67] phi from testProcport::@10 to print_str [phi:testProcport::@10->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@10->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str5 [phi:testProcport::@10->print_str#1] -- pbuz1=pbuc1 
  lda #<str5
  sta.z print_str.str
  lda #>str5
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@11
  // [107] print_uchar::b#5 = *BASIC_ROM -- vbuxx=_deref_pbuc1 
  ldx BASIC_ROM
  // [108] call print_uchar
  // [130] phi from testProcport::@11 to print_uchar [phi:testProcport::@11->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#5 [phi:testProcport::@11->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [109] phi from testProcport::@11 to testProcport::@12 [phi:testProcport::@11->testProcport::@12]
  // testProcport::@12
  // [110] call print_str
  // [67] phi from testProcport::@12 to print_str [phi:testProcport::@12->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@12->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str5 [phi:testProcport::@12->print_str#1] -- pbuz1=pbuc1 
  lda #<str5
  sta.z print_str.str
  lda #>str5
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@13
  // [111] print_uchar::b#6 = *IO_RAM -- vbuxx=_deref_pbuc1 
  ldx IO_RAM
  // [112] call print_uchar
  // [130] phi from testProcport::@13 to print_uchar [phi:testProcport::@13->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#6 [phi:testProcport::@13->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [113] phi from testProcport::@13 to testProcport::@14 [phi:testProcport::@13->testProcport::@14]
  // testProcport::@14
  // [114] call print_str
  // [67] phi from testProcport::@14 to print_str [phi:testProcport::@14->print_str]
  // [67] phi print_char_cursor#124 = print_char_cursor#67 [phi:testProcport::@14->print_str#0] -- register_copy 
  // [67] phi print_str::str#13 = testProcport::str5 [phi:testProcport::@14->print_str#1] -- pbuz1=pbuc1 
  lda #<str5
  sta.z print_str.str
  lda #>str5
  sta.z print_str.str+1
  jsr print_str
  // testProcport::@15
  // [115] print_uchar::b#7 = *KERNAL_ROM -- vbuxx=_deref_pbuc1 
  ldx KERNAL_ROM
  // [116] call print_uchar
  // [130] phi from testProcport::@15 to print_uchar [phi:testProcport::@15->print_uchar]
  // [130] phi print_uchar::b#8 = print_uchar::b#7 [phi:testProcport::@15->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [117] phi from testProcport::@15 to testProcport::@16 [phi:testProcport::@15->testProcport::@16]
  // testProcport::@16
  // [118] call print_ln
  // [74] phi from testProcport::@16 to print_ln [phi:testProcport::@16->print_ln]
  // [74] phi print_char_cursor#118 = print_char_cursor#67 [phi:testProcport::@16->print_ln#0] -- register_copy 
  // [74] phi print_line_cursor#69 = print_line_cursor#0 [phi:testProcport::@16->print_ln#1] -- register_copy 
  jsr print_ln
  // testProcport::@return
  // [119] return 
  rts
.segment Data
  str: .text " "
  .byte 0
.segment Data
  str1: .text "   "
  .byte 0
.segment Data
  str3: .text "  "
  .byte 0
.segment Data
  str5: .text "    "
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

