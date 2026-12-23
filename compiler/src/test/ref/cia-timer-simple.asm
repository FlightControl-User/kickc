  // Commodore 64 PRG executable file
.file [name="cia-timer-simple.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Setup and run a simple CIA-timer
  // Global constants and variables

    // constants
  /// Timer Control - Start/stop timer (0:stop, 1: start)
  .label CIA_TIMER_CONTROL_START = 1
  /// Timer B Control - Timer counts (00:system cycles, 01: CNT pulses, 10: timer A underflow, 11: time A underflow while CNT is high)
  .label CIA_TIMER_CONTROL_B_COUNT_UNDERFLOW_A = $40
  .label OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL = $e
  .label OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL = $f
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00
  /// CIA#2 timer A&B as one single 32-bit value
  .label CIA2_TIMER_AB = $dd04
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // clock
// Returns the processor clock time used since the beginning of an implementation defined era (normally the beginning of the program).
// This uses CIA #2 Timer A+B on the C64, and must be initialized using clock_start()
// __zp(9) unsigned long clock()
clock: {

    // constants

    // variables

  .label return = 9
    // [13] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) = 0 -- _deref_pbuc1=vbuc2 
  // Stop the timer
  lda #0
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  // [14] clock::return#0 = $ffffffff - *CIA2_TIMER_AB -- vduz1=vduc1_minus__deref_pduc2 
  lda #<$ffffffff
  sec
  sbc CIA2_TIMER_AB
  sta.z return
  lda #>$ffffffff
  sbc CIA2_TIMER_AB+1
  sta.z return+1
  lda #<$ffffffff>>$10
  sbc CIA2_TIMER_AB+2
  sta.z return+2
  lda #>$ffffffff>>$10
  sbc CIA2_TIMER_AB+3
  sta.z return+3
  // [15] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) = CIA_TIMER_CONTROL_START -- _deref_pbuc1=vbuc2 
  // Start the timer
  lda #CIA_TIMER_CONTROL_START
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  // clock::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // clock_start
// Reset & start the processor clock time. The value can be read using clock().
// This uses CIA #2 Timer A+B on the C64
// void clock_start()
clock_start: {

    // constants

    // variables

    // [7] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) = 0 -- _deref_pbuc1=vbuc2 
  // Setup CIA#2 timer A to count (down) CPU cycles
  lda #0
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  // [8] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL) = CIA_TIMER_CONTROL_B_COUNT_UNDERFLOW_A -- _deref_pbuc1=vbuc2 
  lda #CIA_TIMER_CONTROL_B_COUNT_UNDERFLOW_A
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL
  // [9] *CIA2_TIMER_AB = $ffffffff -- _deref_pduc1=vduc2 
  lda #<$ffffffff
  sta CIA2_TIMER_AB
  lda #>$ffffffff
  sta CIA2_TIMER_AB+1
  lda #<$ffffffff>>$10
  sta CIA2_TIMER_AB+2
  lda #>$ffffffff>>$10
  sta CIA2_TIMER_AB+3
  // [10] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL) = CIA_TIMER_CONTROL_START|CIA_TIMER_CONTROL_B_COUNT_UNDERFLOW_A -- _deref_pbuc1=vbuc2 
  lda #CIA_TIMER_CONTROL_START|CIA_TIMER_CONTROL_B_COUNT_UNDERFLOW_A
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL
  // [11] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) = CIA_TIMER_CONTROL_START -- _deref_pbuc1=vbuc2 
  lda #CIA_TIMER_CONTROL_START
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  // clock_start::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // print_uint_at
// Print a unsigned int as HEX at a specific position
// void print_uint_at(__zp(7) unsigned int w, __zp(4) char *at)
print_uint_at: {

    // constants

    // variables

  .label at = 4
  .label w = 7
    // [23] print_uchar_at::b#0 = byte1  print_uint_at::w#2 -- vbuz1=_byte1_vwuz2 
  lda.z w+1
  sta.z print_uchar_at.b
  // [24] print_uchar_at::at#0 = print_uint_at::at#2
  // [25] call print_uchar_at
  // [30] phi from print_uint_at to print_uchar_at [phi:print_uint_at->print_uchar_at]
  // [30] phi print_uchar_at::at#2 = print_uchar_at::at#0 [phi:print_uint_at->print_uchar_at#0] -- register_copy 
  // [30] phi print_uchar_at::b#2 = print_uchar_at::b#0 [phi:print_uint_at->print_uchar_at#1] -- register_copy 
  jsr print_uchar_at
  // print_uint_at::@1
  // [26] print_uchar_at::b#1 = byte0  print_uint_at::w#2 -- vbuz1=_byte0_vwuz2 
  lda.z w
  sta.z print_uchar_at.b
  // [27] print_uchar_at::at#1 = print_uint_at::at#2 + 2 -- pbuz1=pbuz1_plus_vbuc1 
  lda #2
  clc
  adc.z print_uchar_at.at
  sta.z print_uchar_at.at
  bcc !+
  inc.z print_uchar_at.at+1
!:
  // [28] call print_uchar_at
  // [30] phi from print_uint_at::@1 to print_uchar_at [phi:print_uint_at::@1->print_uchar_at]
  // [30] phi print_uchar_at::at#2 = print_uchar_at::at#1 [phi:print_uint_at::@1->print_uchar_at#0] -- register_copy 
  // [30] phi print_uchar_at::b#2 = print_uchar_at::b#1 [phi:print_uint_at::@1->print_uchar_at#1] -- register_copy 
  jsr print_uchar_at
  // print_uint_at::@return
  // [29] return 
  rts
}

    // code segment
.segment Code
  // print_ulong_at
// Print a unsigned long as HEX at a specific position
// void print_ulong_at(__zp(9) unsigned long dw, char *at)
print_ulong_at: {

    // constants

    // variables

  .label dw = 9
    // [17] print_uint_at::w#0 = word1  print_ulong_at::dw#0 -- vwuz1=_word1_vduz2 
  lda.z dw+2
  sta.z print_uint_at.w
  lda.z dw+3
  sta.z print_uint_at.w+1
  // [18] call print_uint_at
  // [22] phi from print_ulong_at to print_uint_at [phi:print_ulong_at->print_uint_at]
  // [22] phi print_uint_at::at#2 = SCREEN [phi:print_ulong_at->print_uint_at#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z print_uint_at.at
  lda #>SCREEN
  sta.z print_uint_at.at+1
  // [22] phi print_uint_at::w#2 = print_uint_at::w#0 [phi:print_ulong_at->print_uint_at#1] -- register_copy 
  jsr print_uint_at
  // print_ulong_at::@1
  // [19] print_uint_at::w#1 = word0  print_ulong_at::dw#0 -- vwuz1=_word0_vduz2 
  lda.z dw
  sta.z print_uint_at.w
  lda.z dw+1
  sta.z print_uint_at.w+1
  // [20] call print_uint_at
  // [22] phi from print_ulong_at::@1 to print_uint_at [phi:print_ulong_at::@1->print_uint_at]
  // [22] phi print_uint_at::at#2 = SCREEN+4 [phi:print_ulong_at::@1->print_uint_at#0] -- pbuz1=pbuc1 
  lda #<SCREEN+4
  sta.z print_uint_at.at
  lda #>SCREEN+4
  sta.z print_uint_at.at+1
  // [22] phi print_uint_at::w#2 = print_uint_at::w#1 [phi:print_ulong_at::@1->print_uint_at#1] -- register_copy 
  jsr print_uint_at
  // print_ulong_at::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // print_uchar_at
// Print a char as HEX at a specific position
// void print_uchar_at(__zp(6) char b, __zp(4) char *at)
print_uchar_at: {

    // constants

    // variables

  .label at = 4
  .label b = 6
    // [31] print_uchar_at::$0 = print_uchar_at::b#2 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z b
  lsr
  lsr
  lsr
  lsr
  // [32] print_char_at::ch#0 = print_hextab[print_uchar_at::$0] -- vbuxx=pbuc1_derefidx_vbuaa 
  tay
  ldx print_hextab,y
  // [33] print_char_at::at#0 = print_uchar_at::at#2 -- pbuz1=pbuz2 
  lda.z at
  sta.z print_char_at.at
  lda.z at+1
  sta.z print_char_at.at+1
  // [34] call print_char_at
// Table of hexadecimal digits
  // [40] phi from print_uchar_at to print_char_at [phi:print_uchar_at->print_char_at]
  // [40] phi print_char_at::at#2 = print_char_at::at#0 [phi:print_uchar_at->print_char_at#0] -- register_copy 
  // [40] phi print_char_at::ch#2 = print_char_at::ch#0 [phi:print_uchar_at->print_char_at#1] -- register_copy 
  jsr print_char_at
  // print_uchar_at::@1
  // [35] print_uchar_at::$2 = print_uchar_at::b#2 & $f -- vbuyy=vbuz1_band_vbuc1 
  lda #$f
  and.z b
  tay
  // [36] print_char_at::at#1 = print_uchar_at::at#2 + 1 -- pbuz1=pbuz2_plus_1 
  clc
  lda.z at
  adc #1
  sta.z print_char_at.at
  lda.z at+1
  adc #0
  sta.z print_char_at.at+1
  // [37] print_char_at::ch#1 = print_hextab[print_uchar_at::$2] -- vbuxx=pbuc1_derefidx_vbuyy 
  ldx print_hextab,y
  // [38] call print_char_at
  // [40] phi from print_uchar_at::@1 to print_char_at [phi:print_uchar_at::@1->print_char_at]
  // [40] phi print_char_at::at#2 = print_char_at::at#1 [phi:print_uchar_at::@1->print_char_at#0] -- register_copy 
  // [40] phi print_char_at::ch#2 = print_char_at::ch#1 [phi:print_uchar_at::@1->print_char_at#1] -- register_copy 
  jsr print_char_at
  // print_uchar_at::@return
  // [39] return 
  rts
}

    // code segment
.segment Code
  // print_char_at
// Print a single char
// void print_char_at(__register(X) char ch, __zp(2) char *at)
print_char_at: {

    // constants

    // variables

  .label at = 2
    // [41] *print_char_at::at#2 = print_char_at::ch#2 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (at),y
  // print_char_at::@return
  // [42] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call clock_start
  // Reset & start the CIA#2 timer A+B
  jsr clock_start
  // [2] phi from main main::@2 to main::@1 [phi:main/main::@2->main::@1]
  // main::@1
__b1:
  // [3] call clock
  jsr clock
  // [4] clock::return#2 = clock::return#0
  // main::@2
  // [5] print_ulong_at::dw#0 = clock::return#2
  // [6] call print_ulong_at
  jsr print_ulong_at
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

