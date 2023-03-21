  // File Comments
// Example program for the Commander X16
// Displays text on the screen by transfering data to VERA
  // Upstart
.cpu _65c02
  // Commodore 64 PRG executable file
.file [name="cx16-text.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  // Global Constants & labels
  .const VERA_INC_1 = $10
  .const VERA_ADDRSEL = 1
  /// VRAM Address of the default screen
  .const DEFAULT_SCREEN = $b000
  .const isr_vsync = $314
  .const SIZEOF_CHAR = 1
  /// $9F20 VRAM Address (7:0)
  .label VERA_ADDRX_L = $9f20
  /// $9F21 VRAM Address (15:8)
  .label VERA_ADDRX_M = $9f21
  /// $9F22 VRAM Address (7:0)
  /// Bit 4-7: Address Increment  The following is the amount incremented per value value:increment
  ///                             0:0, 1:1, 2:2, 3:4, 4:8, 5:16, 6:32, 7:64, 8:128, 9:256, 10:512, 11:40, 12:80, 13:160, 14:320, 15:640
  /// Bit 3: DECR Setting the DECR bit, will decrement instead of increment by the value set by the 'Address Increment' field.
  /// Bit 0: VRAM Address (16)
  .label VERA_ADDRX_H = $9f22
  /// $9F23	DATA0	VRAM Data port 0
  .label VERA_DATA0 = $9f23
  /// $9F25	CTRL Control
  /// Bit 7: Reset
  /// Bit 1: DCSEL
  /// Bit 2: ADDRSEL
  .label VERA_CTRL = $9f25
  .label BRAM = 0
  .label BROM = 1
.segment Code
  // __start
__start: {
    // __start::__init1
    // __export volatile __address(0x00) unsigned char BRAM = 0
    // [1] BRAM = 0 -- vbuz1=vbuc1 
    lda #0
    sta.z BRAM
    // __export volatile __address(0x01) unsigned char BROM = 4
    // [2] BROM = 4 -- vbuz1=vbuc1 
    lda #4
    sta.z BROM
    // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
    // __start::@1
    // [4] call main
    // [6] phi from __start::@1 to main [phi:__start::@1->main]
    jsr main
    // __start::@return
    // [5] return 
    rts
}
  // main
main: {
    .label vaddr = $2a
    .label vaddr_1 = $28
    .label i = $27
    // [7] phi from main to main::@1 [phi:main->main::@1]
    // [7] phi main::vaddr#3 = DEFAULT_SCREEN [phi:main->main::@1#0] -- vwuz1=vwuc1 
    lda #<DEFAULT_SCREEN
    sta.z vaddr_1
    lda #>DEFAULT_SCREEN
    sta.z vaddr_1+1
    // [7] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
    lda #0
    sta.z i
    // main::@1
  __b1:
    // for(char i=0;MSG[i];i++)
    // [8] if(0!=main::MSG[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuz1_then_la1 
    ldy.z i
    lda MSG,y
    cmp #0
    bne __b2
    // [9] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
    // main::@3
    // memcpy_vram_ram(1, DEFAULT_SCREEN+0x100, MSG2, sizeof(MSG2))
    // [10] call memcpy_vram_ram
    // Space is 0x20, red background black foreground
    jsr memcpy_vram_ram
    // main::@return
    // }
    // [11] return 
    rts
    // main::@2
  __b2:
    // vpoke(0, vaddr++, MSG[i])
    // [12] vpoke::vaddr#0 = main::vaddr#3 -- vwuz1=vwuz2 
    lda.z vaddr_1
    sta.z vpoke.vaddr
    lda.z vaddr_1+1
    sta.z vpoke.vaddr+1
    // [13] vpoke::data#0 = main::MSG[main::i#2] -- vbuz1=pbuc1_derefidx_vbuz2 
    ldy.z i
    lda MSG,y
    sta.z vpoke.data
    // [14] call vpoke
    // [29] phi from main::@2 to vpoke [phi:main::@2->vpoke]
    // [29] phi vpoke::data#2 = vpoke::data#0 [phi:main::@2->vpoke#0] -- register_copy 
    // [29] phi vpoke::vaddr#2 = vpoke::vaddr#0 [phi:main::@2->vpoke#1] -- register_copy 
    jsr vpoke
    // main::@4
    // vpoke(0, vaddr++, MSG[i]);
    // [15] main::vaddr#1 = ++ main::vaddr#3 -- vwuz1=_inc_vwuz2 
    clc
    lda.z vaddr_1
    adc #1
    sta.z vaddr
    lda.z vaddr_1+1
    adc #0
    sta.z vaddr+1
    // vpoke(0, vaddr++, 0x21)
    // [16] vpoke::vaddr#1 = main::vaddr#1 -- vwuz1=vwuz2 
    lda.z vaddr
    sta.z vpoke.vaddr
    lda.z vaddr+1
    sta.z vpoke.vaddr+1
    // [17] call vpoke
  // Message
    // [29] phi from main::@4 to vpoke [phi:main::@4->vpoke]
    // [29] phi vpoke::data#2 = $21 [phi:main::@4->vpoke#0] -- vbuz1=vbuc1 
    lda #$21
    sta.z vpoke.data
    // [29] phi vpoke::vaddr#2 = vpoke::vaddr#1 [phi:main::@4->vpoke#1] -- register_copy 
    jsr vpoke
    // main::@5
    // vpoke(0, vaddr++, 0x21);
    // [18] main::vaddr#2 = ++ main::vaddr#1 -- vwuz1=_inc_vwuz2 
    clc
    lda.z vaddr
    adc #1
    sta.z vaddr_1
    lda.z vaddr+1
    adc #0
    sta.z vaddr_1+1
    // for(char i=0;MSG[i];i++)
    // [19] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
    inc.z i
    // [7] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
    // [7] phi main::vaddr#3 = main::vaddr#2 [phi:main::@5->main::@1#0] -- register_copy 
    // [7] phi main::i#2 = main::i#1 [phi:main::@5->main::@1#1] -- register_copy 
    jmp __b1
  .segment Data
    // Copy message to screen one char at a time
    MSG: .text "hello world!"
    .byte 0
    // Copy message (and colors) to screen using memcpy_to_vram
    MSG2: .text "h e l l o   w o r l d ! "
    .byte 0
}
.segment Code
  // memcpy_vram_ram
/**
 * @brief Copy block of memory from ram to vram.
 * Copies num bytes from the ram source pointer to the vram bank/offset.
 *
 * @param dbank_vram Destination vram bank.
 * @param doffset_vram The destination vram offset, 0x0000 till 0xFFFF)
 * @param sptr_ram Source pointer in ram.
 * @param num Amount of bytes to copy.
 */
// void memcpy_vram_ram(char dbank_vram, unsigned int doffset_vram, char *sptr_ram, unsigned int num)
memcpy_vram_ram: {
    .const doffset_vram = DEFAULT_SCREEN+$100
    .const num = $19*SIZEOF_CHAR
    .const dbank_vram = 1
    // Transfer the data
    .label end = main.MSG2+num
    .label s = $22
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [20] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // *VERA_ADDRX_L = BYTE0(doffset_vram)
    // [21] *VERA_ADDRX_L = 0 -- _deref_pbuc1=vbuc2 
    lda #0
    sta VERA_ADDRX_L
    // *VERA_ADDRX_M = BYTE1(doffset_vram)
    // [22] *VERA_ADDRX_M = byte1 memcpy_vram_ram::doffset_vram#0 -- _deref_pbuc1=vbuc2 
    lda #>doffset_vram
    sta VERA_ADDRX_M
    // *VERA_ADDRX_H = dbank_vram | VERA_INC_1
    // [23] *VERA_ADDRX_H = memcpy_vram_ram::dbank_vram#0|VERA_INC_1 -- _deref_pbuc1=vbuc2 
    lda #dbank_vram|VERA_INC_1
    sta VERA_ADDRX_H
    // [24] phi from memcpy_vram_ram to memcpy_vram_ram::@1 [phi:memcpy_vram_ram->memcpy_vram_ram::@1]
    // [24] phi memcpy_vram_ram::s#2 = main::MSG2 [phi:memcpy_vram_ram->memcpy_vram_ram::@1#0] -- pbuz1=pbuc1 
    lda #<main.MSG2
    sta.z s
    lda #>main.MSG2
    sta.z s+1
    // memcpy_vram_ram::@1
  __b1:
    // for (char *s = sptr_ram; s != end; s++)
    // [25] if(memcpy_vram_ram::s#2!=memcpy_vram_ram::end#0) goto memcpy_vram_ram::@2 -- pbuz1_neq_pbuc1_then_la1 
    lda.z s+1
    cmp #>end
    bne __b2
    lda.z s
    cmp #<end
    bne __b2
    // memcpy_vram_ram::@return
    // }
    // [26] return 
    rts
    // memcpy_vram_ram::@2
  __b2:
    // *VERA_DATA0 = *s
    // [27] *VERA_DATA0 = *memcpy_vram_ram::s#2 -- _deref_pbuc1=_deref_pbuz1 
    ldy #0
    lda (s),y
    sta VERA_DATA0
    // for (char *s = sptr_ram; s != end; s++)
    // [28] memcpy_vram_ram::s#1 = ++ memcpy_vram_ram::s#2 -- pbuz1=_inc_pbuz1 
    inc.z s
    bne !+
    inc.z s+1
  !:
    // [24] phi from memcpy_vram_ram::@2 to memcpy_vram_ram::@1 [phi:memcpy_vram_ram::@2->memcpy_vram_ram::@1]
    // [24] phi memcpy_vram_ram::s#2 = memcpy_vram_ram::s#1 [phi:memcpy_vram_ram::@2->memcpy_vram_ram::@1#0] -- register_copy 
    jmp __b1
}
  // vpoke
/**
 * @brief Put a single byte into VRAM.
 * Uses VERA DATA0.
 *
 * @param vbank Which 64K VRAM bank to put data into (0/1).
 * @param vaddr The address in VRAM.
 * @param data The data to put into VRAM.
 */
// void vpoke(char vbank, __zp($22) unsigned int vaddr, __zp($26) char data)
vpoke: {
    .label __0 = $24
    .label __1 = $25
    .label vaddr = $22
    .label data = $26
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [30] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(vaddr)
    // [31] vpoke::$0 = byte0  vpoke::vaddr#2 -- vbuz1=_byte0_vwuz2 
    lda.z vaddr
    sta.z __0
    // *VERA_ADDRX_L = BYTE0(vaddr)
    // [32] *VERA_ADDRX_L = vpoke::$0 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_L
    // BYTE1(vaddr)
    // [33] vpoke::$1 = byte1  vpoke::vaddr#2 -- vbuz1=_byte1_vwuz2 
    lda.z vaddr+1
    sta.z __1
    // *VERA_ADDRX_M = BYTE1(vaddr)
    // [34] *VERA_ADDRX_M = vpoke::$1 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_M
    // *VERA_ADDRX_H = VERA_INC_0 | vbank
    // [35] *VERA_ADDRX_H = 0 -- _deref_pbuc1=vbuc2 
    lda #0
    sta VERA_ADDRX_H
    // *VERA_DATA0 = data
    // [36] *VERA_DATA0 = vpoke::data#2 -- _deref_pbuc1=vbuz1 
    lda.z data
    sta VERA_DATA0
    // vpoke::@return
    // }
    // [37] return 
    rts
}
  // File Data
