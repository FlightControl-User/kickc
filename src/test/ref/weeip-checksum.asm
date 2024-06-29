  // Commodore 64 PRG executable file
.file [name="weeip-checksum.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/**
 * @file checksum.c
 * @brief Helper functions for calculating IP checksums.
 * @compiler CPIK 0.7.3 / MCC18 3.36
 * @author Bruno Basseto (bruno@wise-ware.org)
 */
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label SIZEOF_UNION_CHKS_T = 2
  .label SCREEN = $400

    // variables

  .label _b16 = 2
  .label _b16_1 = 4
    // code segment
.segment Code
  // add_checksum
/**
 * Sums a 16-bit word to the current checksum value.
 * Optimized for 8-bit word processors.
 * The result is found in chks.
 * @param v Value to sum.
 */
// void add_checksum(__zp(6) unsigned int v)
add_checksum: {

    // constants

    // variables

  .label add_checksum__14 = 6
  .label add_checksum__15 = 8
  .label add_checksum__3 = 6
  .label add_checksum__6 = 8
  .label v = $a
    // [9] _a#0 = *((char *)&chks) -- vbuaa=_deref_pbuc1 
  /*
    * First byte (MSB).
    */
  lda chks
  // [10] add_checksum::$0 = byte1  add_checksum::v#3 -- vbuxx=_byte1_vwuz1 
  ldx.z v+1
  // [11] add_checksum::$14 = (unsigned int)_a#0 -- vwuz1=_word_vbuaa 
  sta.z add_checksum__14
  lda #0
  sta.z add_checksum__14+1
  // [12] _b16#0 = add_checksum::$14 + add_checksum::$0 -- vwuz1=vwuz1_plus_vbuxx 
  txa
  clc
  adc.z _b16
  sta.z _b16
  bcc !+
  inc.z _b16+1
!:
  // [13] _b#0 = byte0  _b16#0 -- vbuxx=_byte0_vwuz1 
  ldx.z _b16
  // [14] add_checksum::$3 = _b16#0 >> 8 -- vwuz1=vwuz1_ror_8 
  lda.z add_checksum__3+1
  sta.z add_checksum__3
  lda #0
  sta.z add_checksum__3+1
  // [15] _c#0 = byte1  add_checksum::$3 -- vbuyy=_byte1_vwuz1 
  tay
  // [16] *((char *)&chks) = _b#0 -- _deref_pbuc1=vbuxx 
  stx chks
  // [17] _a#1 = *((char *)&chks+1) -- vbuaa=_deref_pbuc1 
  /*
    * Second byte (LSB).
    */
  lda chks+1
  // [18] add_checksum::$5 = byte0  add_checksum::v#3 -- vbuxx=_byte0_vwuz1 
  ldx.z v
  // [19] add_checksum::$15 = (unsigned int)_a#1 -- vwuz1=_word_vbuaa 
  sta.z add_checksum__15
  tya
  sta.z add_checksum__15+1
  // [20] add_checksum::$6 = add_checksum::$15 + add_checksum::$5 -- vwuz1=vwuz1_plus_vbuxx 
  txa
  clc
  adc.z add_checksum__6
  sta.z add_checksum__6
  bcc !+
  inc.z add_checksum__6+1
!:
  // [21] _b16#1 = add_checksum::$6 + _c#0 -- vwuz1=vwuz1_plus_vbuyy 
  tya
  clc
  adc.z _b16_1
  sta.z _b16_1
  bcc !+
  inc.z _b16_1+1
!:
  // [22] _b#1 = byte0  _b16#1 -- vbuxx=_byte0_vwuz1 
  ldx.z _b16_1
  // [23] _c#1 = byte1  _b16#1 -- vbuaa=_byte1_vwuz1 
  lda.z _b16_1+1
  // [24] *((char *)&chks+1) = _b#1 -- _deref_pbuc1=vbuxx 
  stx chks+1
  // [25] if(0==_c#1) goto add_checksum::@return -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __breturn
  // add_checksum::@1
  // [26] *((char *)&chks) = ++ *((char *)&chks) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc chks
  // [27] if(*((char *)&chks)!=0) goto add_checksum::@return -- _deref_pbuc1_neq_0_then_la1 
  lda chks
  bne __breturn
  // add_checksum::@2
  // [28] *((char *)&chks+1) = ++ *((char *)&chks+1) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc chks+1
  // add_checksum::@return
__breturn:
  // [29] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((unsigned int *)&chks) = 0 -- _deref_pwuc1=vbuc2 
  lda #<0
  sta chks
  sta chks+1
  // [1] call add_checksum
  // [8] phi from main to add_checksum [phi:main->add_checksum]
  // [8] phi add_checksum::v#3 = $1234 [phi:main->add_checksum#0] -- vwuz1=vwuc1 
  lda #<$1234
  sta.z add_checksum.v
  lda #>$1234
  sta.z add_checksum.v+1
  jsr add_checksum
  // main::@1
  // [2] *SCREEN = *((unsigned int *)&chks) -- _deref_pwuc1=_deref_pwuc2 
  lda chks
  sta SCREEN
  lda chks+1
  sta SCREEN+1
  // [3] call add_checksum
  // [8] phi from main::@1 to add_checksum [phi:main::@1->add_checksum]
  // [8] phi add_checksum::v#3 = $2345 [phi:main::@1->add_checksum#0] -- vwuz1=vwuc1 
  lda #<$2345
  sta.z add_checksum.v
  lda #>$2345
  sta.z add_checksum.v+1
  jsr add_checksum
  // main::@2
  // [4] *(SCREEN+1*SIZEOF_UNSIGNED_INT) = *((unsigned int *)&chks) -- _deref_pwuc1=_deref_pwuc2 
  lda chks
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  lda chks+1
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // [5] call add_checksum
  // [8] phi from main::@2 to add_checksum [phi:main::@2->add_checksum]
  // [8] phi add_checksum::v#3 = $3456 [phi:main::@2->add_checksum#0] -- vwuz1=vwuc1 
  lda #<$3456
  sta.z add_checksum.v
  lda #>$3456
  sta.z add_checksum.v+1
  jsr add_checksum
  // main::@3
  // [6] *(SCREEN+1*SIZEOF_UNSIGNED_INT) = *((unsigned int *)&chks) -- _deref_pwuc1=_deref_pwuc2 
  lda chks
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  lda chks+1
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  chks: .fill SIZEOF_UNION_CHKS_T, 0

