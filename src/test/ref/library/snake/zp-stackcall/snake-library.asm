  // Commodore 64 PRG executable file
.file [name="plot-lib.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Plots a dot character on the screen on a Commodore 64.
// Uses plot_lib library to draw the characters.
// Consult the readme.md for details.
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

  .label length = $17
  .label lfsr = $18
  .label step = $19
    // code segment
.segment Code
  // get_random_seed
// void get_random_seed()
get_random_seed: {

    // constants

    // variables

    // [11] lfsr#0 = *((char *) 53266) -- vbuz1=_deref_pbuc1 
  // Read the low and high bytes of CIA timer A
  lda $d012
  sta.z lfsr
  // get_random_seed::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // get_random
// __register(X) char get_random()
get_random: {

    // constants

    // variables

  .label get_random__2 = $1a
  .label get_random__4 = $1b
  .label get_random__7 = $1c
    // [100] get_random::$0 = lfsr#15 >> 2 -- vbuxx=vbuz1_ror_2 
  lda.z lfsr
  lsr
  lsr
  tax
  // [101] get_random::$1 = lfsr#15 ^ get_random::$0 -- vbuxx=vbuz1_bxor_vbuxx 
  txa
  eor.z lfsr
  tax
  // [102] get_random::$2 = lfsr#15 >> 3 -- vbuz1=vbuz2_ror_3 
  lda.z lfsr
  lsr
  lsr
  lsr
  sta.z get_random__2
  // [103] get_random::$3 = get_random::$1 ^ get_random::$2 -- vbuxx=vbuxx_bxor_vbuz1 
  txa
  eor.z get_random__2
  tax
  // [104] get_random::$4 = lfsr#15 >> 4 -- vbuz1=vbuz2_ror_4 
  lda.z lfsr
  lsr
  lsr
  lsr
  lsr
  sta.z get_random__4
  // [105] get_random::$5 = get_random::$3 ^ get_random::$4 -- vbuxx=vbuxx_bxor_vbuz1 
  txa
  eor.z get_random__4
  tax
  // [106] bit#0 = get_random::$5 & 1 -- vbuxx=vbuxx_band_vbuc1 
  lda #1
  axs #0
  // [107] get_random::$7 = lfsr#15 >> 1 -- vbuz1=vbuz1_ror_1 
  lsr.z get_random__7
  // [108] get_random::$8 = bit#0 << 7 -- vbuxx=vbuxx_rol_7 
  txa
  asl
  asl
  asl
  asl
  asl
  asl
  asl
  tax
  // [109] lfsr#16 = get_random::$7 | get_random::$8 -- vbuz1=vbuz1_bor_vbuxx 
  txa
  ora.z lfsr
  sta.z lfsr
  // [110] get_random::return#0 = lfsr#16 -- vbuxx=vbuz1 
  tax
  // get_random::@return
  // [111] return 
  rts
}

    // code segment
.segment Code
  // delay
// void delay(unsigned int cycles)
delay: {

    // constants
  .const cycles = $3e8

    // variables

  .label i = $1d
    // [113] phi from delay to delay::@1 [phi:delay->delay::@1]
  // [113] phi delay::i#3 = 0 [phi:delay->delay::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // delay::@1
__b1:
  // [114] if(delay::i#3<delay::cycles#0) goto delay::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>cycles
  bcc __b2
  bne !+
  lda.z i
  cmp #<cycles
  bcc __b2
!:
  // delay::@return
  // [115] return 
  rts
  // delay::@2
__b2:
  // [116] delay::i#2 = ++ delay::i#3 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [113] phi from delay::@2 to delay::@1 [phi:delay::@2->delay::@1]
  // [113] phi delay::i#3 = delay::i#2 [phi:delay::@2->delay::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // snake_game
// void snake_game()
snake_game: {

    // constants

    // variables

  .label direction = $29
  .label i = $2a
  .label i1 = $2c
  .label new_direction = $2e
  .label snake_game__29 = $1d
  .label snake_game__39 = $2f
  .label snake_game__40 = $31
  .label snake_game__41 = $33
  .label snake_game__42 = $35
  .label snake_game__43 = $1d
  .label snake_game__44 = $37
  .label x = $39
  .label y = $3a
    // [13] *snake_game::snake_x = $28/2 -- _deref_pbuc1=vbuc2 
  // Initial position of the snake
  lda #$28/2
  sta snake_x
  // [14] *snake_game::snake_y = $19/2 -- _deref_pbuc1=vbuc2 
  lda #$19/2
  sta snake_y
  // [15] stackpush(char) = $51 -- _stackpushbyte_=vbuc1 
  lda #$51
  pha
  // [16] stackpush(char) = $28/2 -- _stackpushbyte_=vbuc1 
  lda #$28/2
  pha
  // [17] stackpush(char) = $19/2 -- _stackpushbyte_=vbuc1 
  lda #$19/2
  pha
  // [18] callexecute cbm_plot  -- call_stack_near 
  jsr plot_lib.cbm_plot
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // [20] phi from snake_game to snake_game::@1 [phi:snake_game->snake_game::@1]
  // [20] phi snake_game::y#10 = $19/2 [phi:snake_game->snake_game::@1#0] -- vbuz1=vbuc1 
  lda #$19/2
  sta.z y
  // [20] phi snake_game::x#10 = $28/2 [phi:snake_game->snake_game::@1#1] -- vbuz1=vbuc1 
  lda #$28/2
  sta.z x
  // [20] phi snake_game::new_direction#4 = 0 [phi:snake_game->snake_game::@1#2] -- vbuz1=vbuc1 
  lda #0
  sta.z new_direction
  // [20] phi snake_game::direction#10 = 0 [phi:snake_game->snake_game::@1#3] -- vbuz1=vbuc1 
  sta.z direction
  // [20] phi length#18 = 1 [phi:snake_game->snake_game::@1#4] -- vbuz1=vbuc1 
  lda #1
  sta.z length
  // [20] phi step#15 = step#12 [phi:snake_game->snake_game::@1#5] -- register_copy 
  // [20] phi lfsr#26 = lfsr#0 [phi:snake_game->snake_game::@1#6] -- register_copy 
  // snake_game::@1
  // [21] phi from snake_game::@1 to snake_game::@2 [phi:snake_game::@1->snake_game::@2]
  // snake_game::@2
__b2:
  // [22] call get_random
  // [99] phi from snake_game::@2 to get_random [phi:snake_game::@2->get_random]
  // [99] phi lfsr#15 = lfsr#26 [phi:snake_game::@2->get_random#0] -- register_copy 
  jsr get_random
  // [23] get_random::return#2 = get_random::return#0
  // snake_game::@26
  // [24] snake_game::$1 = get_random::return#2
  // [25] snake_game::$2 = snake_game::$1 & $20-1 -- vbuxx=vbuxx_band_vbuc1 
  lda #$20-1
  axs #0
  // [26] if(snake_game::$2>=$f+1) goto snake_game::@3 -- vbuxx_ge_vbuc1_then_la1 
  cpx #$f+1
  bcs __b3
  // snake_game::@28
  // [27] if(step#15>=3+1) goto snake_game::@21 -- vbuz1_ge_vbuc1_then_la1 
  lda.z step
  cmp #3+1
  bcc !__b21+
  jmp __b21
!__b21:
  // [28] phi from snake_game::@28 to snake_game::@3 [phi:snake_game::@28->snake_game::@3]
  // [28] phi from snake_game::@26 to snake_game::@3 [phi:snake_game::@26->snake_game::@3]
  // [28] phi step#1 = step#15 [phi:snake_game::@26->snake_game::@3#0] -- register_copy 
  // [28] phi lfsr#38 = lfsr#16 [phi:snake_game::@26->snake_game::@3#1] -- register_copy 
  // [28] phi snake_game::new_direction#17 = snake_game::new_direction#4 [phi:snake_game::@26->snake_game::@3#2] -- register_copy 
  // snake_game::@3
__b3:
  // [29] snake_game::$12 = snake_game::direction#10 + 2 -- vbuxx=vbuz1_plus_2 
  ldx.z direction
  inx
  inx
  // [30] snake_game::$13 = snake_game::$12 & 3 -- vbuxx=vbuxx_band_vbuc1 
  lda #3
  axs #0
  // [31] if(snake_game::$13==snake_game::new_direction#17) goto snake_game::@4 -- vbuxx_eq_vbuz1_then_la1 
  cpx.z new_direction
  beq __b4
  // snake_game::@22
  // [32] snake_game::direction#35 = snake_game::new_direction#17 -- vbuz1=vbuz2 
  lda.z new_direction
  sta.z direction
  // [33] phi from snake_game::@22 snake_game::@3 to snake_game::@4 [phi:snake_game::@22/snake_game::@3->snake_game::@4]
  // [33] phi snake_game::direction#22 = snake_game::direction#35 [phi:snake_game::@22/snake_game::@3->snake_game::@4#0] -- register_copy 
  // snake_game::@4
__b4:
  // [34] if(snake_game::direction#22==0) goto snake_game::@5 -- vbuz1_eq_0_then_la1 
  lda.z direction
  bne !__b5+
  jmp __b5
!__b5:
  // snake_game::@23
  // [35] if(snake_game::direction#22==1) goto snake_game::@6 -- vbuz1_eq_vbuc1_then_la1 
  // Move right
  lda #1
  cmp.z direction
  bne !__b6+
  jmp __b6
!__b6:
  // snake_game::@24
  // [36] if(snake_game::direction#22==2) goto snake_game::@7 -- vbuz1_eq_vbuc1_then_la1 
  // Move down
  lda #2
  cmp.z direction
  bne !__b7+
  jmp __b7
!__b7:
  // snake_game::@25
  // [37] if(snake_game::direction#22==3) goto snake_game::@8 -- vbuz1_eq_vbuc1_then_la1 
  // Move left
  lda #3
  cmp.z direction
  bne !__b8+
  jmp __b8
!__b8:
  // [38] phi from snake_game::@10 snake_game::@11 snake_game::@25 snake_game::@31 snake_game::@32 to snake_game::@9 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9]
  // [38] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9#0] -- register_copy 
  // [38] phi snake_game::x#18 = snake_game::x#4 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9#1] -- register_copy 
  jmp __b9
  // [38] phi from snake_game::@7 to snake_game::@9 [phi:snake_game::@7->snake_game::@9]
__b10:
  // [38] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@7->snake_game::@9#0] -- register_copy 
  // [38] phi snake_game::x#18 = $28-1 [phi:snake_game::@7->snake_game::@9#1] -- vbuz1=vbuc1 
  lda #$28-1
  sta.z x
  jmp __b9
  // [38] phi from snake_game::@8 to snake_game::@9 [phi:snake_game::@8->snake_game::@9]
__b11:
  // [38] phi snake_game::y#17 = $19-1 [phi:snake_game::@8->snake_game::@9#0] -- vbuz1=vbuc1 
  lda #$19-1
  sta.z y
  // [38] phi snake_game::x#18 = snake_game::x#10 [phi:snake_game::@8->snake_game::@9#1] -- register_copy 
  // snake_game::@9
__b9:
  // [39] phi from snake_game::@9 to snake_game::@12 [phi:snake_game::@9->snake_game::@12]
  // [39] phi snake_game::i#2 = 0 [phi:snake_game::@9->snake_game::@12#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
// Check for collision with itself
  // snake_game::@12
__b12:
  // [40] if(snake_game::i#2<length#18) goto snake_game::@13 -- vwuz1_lt_vbuz2_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp.z length
  bcs !__b13+
  jmp __b13
!__b13:
!:
  // snake_game::@14
  // [41] snake_game::i1#0 = (unsigned int)length#18 -- vwuz1=_word_vbuz2 
  lda.z length
  sta.z i1
  lda #0
  sta.z i1+1
  // [42] phi from snake_game::@14 snake_game::@17 to snake_game::@16 [phi:snake_game::@14/snake_game::@17->snake_game::@16]
__b14:
  // [42] phi snake_game::i1#2 = snake_game::i1#0 [phi:snake_game::@14/snake_game::@17->snake_game::@16#0] -- register_copy 
// Move the snake
  // snake_game::@16
  // [43] if(snake_game::i1#2>0) goto snake_game::@17 -- vwuz1_gt_0_then_la1 
  lda.z i1+1
  bne __b17
  lda.z i1
  bne __b17
!:
  // snake_game::@18
  // [44] *snake_game::snake_x = snake_game::x#18 -- _deref_pbuc1=vbuz1 
  lda.z x
  sta snake_x
  // [45] *snake_game::snake_y = snake_game::y#17 -- _deref_pbuc1=vbuz1 
  lda.z y
  sta snake_y
  // [46] stackpush(char) = $51 -- _stackpushbyte_=vbuc1 
  // Plot the new head and clear the tail
  lda #$51
  pha
  // [47] stackpush(char) = snake_game::x#18 -- _stackpushbyte_=vbuz1 
  lda.z x
  pha
  // [48] stackpush(char) = snake_game::y#17 -- _stackpushbyte_=vbuz1 
  lda.z y
  pha
  // [49] callexecute cbm_plot  -- call_stack_near 
  jsr plot_lib.cbm_plot
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // [51] stackpush(char) = $20 -- _stackpushbyte_=vbuc1 
  lda #$20
  pha
  // [52] stackpush(char) = snake_game::snake_x[length#18] -- _stackpushbyte_=pbuc1_derefidx_vbuz1 
  ldy.z length
  lda snake_x,y
  pha
  // [53] stackpush(char) = snake_game::snake_y[length#18] -- _stackpushbyte_=pbuc1_derefidx_vbuz1 
  lda snake_y,y
  pha
  // [54] callexecute cbm_plot  -- call_stack_near 
  jsr plot_lib.cbm_plot
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // [56] step#2 = ++ step#1 -- vbuz1=_inc_vbuz1 
  inc.z step
  // [57] snake_game::$33 = step#2 & 4-1 -- vbuxx=vbuz1_band_vbuc1 
  lda #4-1
  and.z step
  tax
  // [58] if(length#18>=$64) goto snake_game::@20 -- vbuz1_ge_vbuc1_then_la1 
  lda.z length
  cmp #$64
  bcs __b20
  // snake_game::@30
  // [59] if(snake_game::$33!=0) goto snake_game::@20 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b20
  // snake_game::@19
  // [60] length#1 = ++ length#18 -- vbuz1=_inc_vbuz1 
  inc.z length
  // [61] phi from snake_game::@18 snake_game::@19 to snake_game::@20 [phi:snake_game::@18/snake_game::@19->snake_game::@20]
  // [61] phi length#26 = length#18 [phi:snake_game::@18/snake_game::@19->snake_game::@20#0] -- register_copy 
  // [61] phi from snake_game::@30 to snake_game::@20 [phi:snake_game::@30->snake_game::@20]
  // snake_game::@20
__b20:
  // [62] call delay
  // [112] phi from snake_game::@20 to delay [phi:snake_game::@20->delay]
  jsr delay
  // [20] phi from snake_game::@20 to snake_game::@1 [phi:snake_game::@20->snake_game::@1]
  // [20] phi snake_game::y#10 = snake_game::y#17 [phi:snake_game::@20->snake_game::@1#0] -- register_copy 
  // [20] phi snake_game::x#10 = snake_game::x#18 [phi:snake_game::@20->snake_game::@1#1] -- register_copy 
  // [20] phi snake_game::new_direction#4 = snake_game::new_direction#17 [phi:snake_game::@20->snake_game::@1#2] -- register_copy 
  // [20] phi snake_game::direction#10 = snake_game::direction#22 [phi:snake_game::@20->snake_game::@1#3] -- register_copy 
  // [20] phi length#18 = length#26 [phi:snake_game::@20->snake_game::@1#4] -- register_copy 
  // [20] phi step#15 = step#2 [phi:snake_game::@20->snake_game::@1#5] -- register_copy 
  // [20] phi lfsr#26 = lfsr#38 [phi:snake_game::@20->snake_game::@1#6] -- register_copy 
  jmp __b2
  // snake_game::@17
__b17:
  // [63] snake_game::$29 = snake_game::i1#2 - 1 -- vwuz1=vwuz2_minus_1 
  lda.z i1
  sec
  sbc #1
  sta.z snake_game__29
  lda.z i1+1
  sbc #0
  sta.z snake_game__29+1
  // [64] snake_game::$41 = snake_game::snake_x + snake_game::$29 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z snake_game__29
  clc
  adc #<snake_x
  sta.z snake_game__41
  lda.z snake_game__29+1
  adc #>snake_x
  sta.z snake_game__41+1
  // [65] snake_game::$42 = snake_game::snake_x + snake_game::i1#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i1
  clc
  adc #<snake_x
  sta.z snake_game__42
  lda.z i1+1
  adc #>snake_x
  sta.z snake_game__42+1
  // [66] *snake_game::$42 = *snake_game::$41 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (snake_game__41),y
  sta (snake_game__42),y
  // [67] snake_game::$43 = snake_game::snake_y + snake_game::$29 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z snake_game__43
  clc
  adc #<snake_y
  sta.z snake_game__43
  lda.z snake_game__43+1
  adc #>snake_y
  sta.z snake_game__43+1
  // [68] snake_game::$44 = snake_game::snake_y + snake_game::i1#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i1
  clc
  adc #<snake_y
  sta.z snake_game__44
  lda.z i1+1
  adc #>snake_y
  sta.z snake_game__44+1
  // [69] *snake_game::$44 = *snake_game::$43 -- _deref_pbuz1=_deref_pbuz2 
  lda (snake_game__43),y
  sta (snake_game__44),y
  // [70] snake_game::i1#1 = -- snake_game::i1#2 -- vwuz1=_dec_vwuz1 
  lda.z i1
  bne !+
  dec.z i1+1
!:
  dec.z i1
  jmp __b14
  // snake_game::@13
__b13:
  // [71] snake_game::$39 = snake_game::snake_x + snake_game::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<snake_x
  sta.z snake_game__39
  lda.z i+1
  adc #>snake_x
  sta.z snake_game__39+1
  // [72] snake_game::$40 = snake_game::snake_y + snake_game::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<snake_y
  sta.z snake_game__40
  lda.z i+1
  adc #>snake_y
  sta.z snake_game__40+1
  // [73] if(*snake_game::$39!=snake_game::x#18) goto snake_game::@15 -- _deref_pbuz1_neq_vbuz2_then_la1 
  ldy #0
  lda (snake_game__39),y
  cmp.z x
  bne __b15
  // snake_game::@29
  // [74] if(*snake_game::$40==snake_game::y#17) goto snake_game::@return -- _deref_pbuz1_eq_vbuz2_then_la1 
  lda.z y
  cmp (snake_game__40),y
  beq __breturn
  // snake_game::@15
__b15:
  // [75] snake_game::i#1 = ++ snake_game::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [39] phi from snake_game::@15 to snake_game::@12 [phi:snake_game::@15->snake_game::@12]
  // [39] phi snake_game::i#2 = snake_game::i#1 [phi:snake_game::@15->snake_game::@12#0] -- register_copy 
  jmp __b12
  // snake_game::@return
__breturn:
  // [76] return 
  rts
  // snake_game::@8
__b8:
  // [77] if(snake_game::y#10==0) goto snake_game::@9 -- vbuz1_eq_0_then_la1 
  lda.z y
  bne !__b11+
  jmp __b11
!__b11:
  // snake_game::@11
  // [78] snake_game::y#4 = -- snake_game::y#10 -- vbuz1=_dec_vbuz1 
  dec.z y
  jmp __b9
  // snake_game::@7
__b7:
  // [79] if(snake_game::x#10==0) goto snake_game::@9 -- vbuz1_eq_0_then_la1 
  lda.z x
  bne !__b10+
  jmp __b10
!__b10:
  // snake_game::@10
  // [80] snake_game::x#4 = -- snake_game::x#10 -- vbuz1=_dec_vbuz1 
  dec.z x
  jmp __b9
  // snake_game::@6
__b6:
  // [81] snake_game::y#1 = ++ snake_game::y#10 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [82] if(snake_game::y#1<$19) goto snake_game::@32 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcs !__b9+
  jmp __b9
!__b9:
  // [38] phi from snake_game::@6 to snake_game::@9 [phi:snake_game::@6->snake_game::@9]
  // [38] phi snake_game::y#17 = 0 [phi:snake_game::@6->snake_game::@9#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [38] phi snake_game::x#18 = snake_game::x#10 [phi:snake_game::@6->snake_game::@9#1] -- register_copy 
  jmp __b9
  // [83] phi from snake_game::@6 to snake_game::@32 [phi:snake_game::@6->snake_game::@32]
  // snake_game::@32
  // snake_game::@5
__b5:
  // [84] snake_game::x#1 = ++ snake_game::x#10 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [85] if(snake_game::x#1<$28) goto snake_game::@31 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcs !__b9+
  jmp __b9
!__b9:
  // [38] phi from snake_game::@5 to snake_game::@9 [phi:snake_game::@5->snake_game::@9]
  // [38] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@5->snake_game::@9#0] -- register_copy 
  // [38] phi snake_game::x#18 = 0 [phi:snake_game::@5->snake_game::@9#1] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  jmp __b9
  // [86] phi from snake_game::@5 to snake_game::@31 [phi:snake_game::@5->snake_game::@31]
  // snake_game::@31
  // [87] phi from snake_game::@28 to snake_game::@21 [phi:snake_game::@28->snake_game::@21]
  // snake_game::@21
__b21:
  // [88] call get_random
  // [99] phi from snake_game::@21 to get_random [phi:snake_game::@21->get_random]
  // [99] phi lfsr#15 = lfsr#16 [phi:snake_game::@21->get_random#0] -- register_copy 
  jsr get_random
  // [89] get_random::return#3 = get_random::return#0
  // snake_game::@27
  // [90] snake_game::$7 = get_random::return#3
  // [91] snake_game::new_direction#1 = snake_game::$7 & 3 -- vbuz1=vbuxx_band_vbuc1 
  lda #3
  sax.z new_direction
  // [92] snake_game::$9 = snake_game::new_direction#1 + $30 -- vbuxx=vbuz1_plus_vbuc1 
  lax.z new_direction
  axs #-[$30]
  // [93] stackpush(char) = snake_game::$9 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [94] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [95] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [96] callexecute cbm_plot  -- call_stack_near 
  jsr plot_lib.cbm_plot
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // [98] call get_random_seed
  jsr get_random_seed
  // [28] phi from snake_game::@27 to snake_game::@3 [phi:snake_game::@27->snake_game::@3]
  // [28] phi step#1 = 0 [phi:snake_game::@27->snake_game::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z step
  // [28] phi lfsr#38 = lfsr#0 [phi:snake_game::@27->snake_game::@3#1] -- register_copy 
  // [28] phi snake_game::new_direction#17 = snake_game::new_direction#1 [phi:snake_game::@27->snake_game::@3#2] -- register_copy 
  jmp __b3
.segment Data
  snake_x: .fill $64, 0
.segment Data
  snake_y: .fill $64, 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi step#12 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z step
  // main::@1
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [3] call get_random_seed
  jsr get_random_seed
  // [4] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [5] callexecute cbm_clear  -- call_stack_near 
  jsr plot_lib.cbm_clear
  // [6] call snake_game
  jsr snake_game
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi step#12 = step#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore

.namespace plot_lib {
    // File Comments
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // cbm_clear
// Define the base address for the screen
// Function to clear the screen by filling it with spaces (0x20)
// void plot_lib.cbm_clear()
cbm_clear: {

    // constants

    // variables

  .label screen_addr = $3b
  .label y = $3d
    // [100] phi from cbm_clear to cbm_clear::@1 [phi:cbm_clear->cbm_clear::@1]
  // [100] phi cbm_clear::screen_addr#4 = (char *) 1024 [phi:cbm_clear->cbm_clear::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen_addr
  lda #>$400
  sta.z screen_addr+1
  // [100] phi cbm_clear::y#3 = 0 [phi:cbm_clear->cbm_clear::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // cbm_clear::@1
__b1:
  // [101] if(cbm_clear::y#3<$19) goto cbm_clear::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcc __b4
  // cbm_clear::@return
  // [102] return 
  rts
  // [103] phi from cbm_clear::@1 to cbm_clear::@2 [phi:cbm_clear::@1->cbm_clear::@2]
__b4:
  // [103] phi cbm_clear::screen_addr#2 = cbm_clear::screen_addr#4 [phi:cbm_clear::@1->cbm_clear::@2#0] -- register_copy 
  // [103] phi cbm_clear::x#3 = 0 [phi:cbm_clear::@1->cbm_clear::@2#1] -- vbuxx=vbuc1 
  ldx #0
  // cbm_clear::@2
__b2:
  // [104] if(cbm_clear::x#3<$28) goto cbm_clear::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b3
  // cbm_clear::@4
  // [105] cbm_clear::y#2 = ++ cbm_clear::y#3 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [100] phi from cbm_clear::@4 to cbm_clear::@1 [phi:cbm_clear::@4->cbm_clear::@1]
  // [100] phi cbm_clear::screen_addr#4 = cbm_clear::screen_addr#2 [phi:cbm_clear::@4->cbm_clear::@1#0] -- register_copy 
  // [100] phi cbm_clear::y#3 = cbm_clear::y#2 [phi:cbm_clear::@4->cbm_clear::@1#1] -- register_copy 
  jmp __b1
  // cbm_clear::@3
__b3:
  // [106] *cbm_clear::screen_addr#2 = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen_addr),y
  // [107] cbm_clear::screen_addr#1 = ++ cbm_clear::screen_addr#2 -- pbuz1=_inc_pbuz1 
  inc.z screen_addr
  bne !+
  inc.z screen_addr+1
!:
  // [108] cbm_clear::x#2 = ++ cbm_clear::x#3 -- vbuxx=_inc_vbuxx 
  inx
  // [103] phi from cbm_clear::@3 to cbm_clear::@2 [phi:cbm_clear::@3->cbm_clear::@2]
  // [103] phi cbm_clear::screen_addr#2 = cbm_clear::screen_addr#1 [phi:cbm_clear::@3->cbm_clear::@2#0] -- register_copy 
  // [103] phi cbm_clear::x#3 = cbm_clear::x#2 [phi:cbm_clear::@3->cbm_clear::@2#1] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // cbm_plot
// Function to plot a character on the screen at (x, y)
// void plot_lib.cbm_plot(__zp($30) char c, __register(Y) char x, __register(A) char y)
cbm_plot: {

    // constants
  .const OFFSET_STACK_C = 2
  .const OFFSET_STACK_X = 1
  .const OFFSET_STACK_Y = 0

    // variables

  .label c = $1f
  .label c_1 = $20
  .label cbm_plot__10 = $21
  .label cbm_plot__4 = $21
  .label cbm_plot__5 = $21
  .label cbm_plot__7 = $21
  .label cbm_plot__8 = $23
  .label cbm_plot__9 = $25
  .label screen_addr = $23
  .label x = $27
  .label y = $28
    // [85] cbm_plot::c#0 = stackidx(char,cbm_plot::OFFSET_STACK_C) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  sta.z c_1
  // [86] cbm_plot::x#0 = stackidx(char,cbm_plot::OFFSET_STACK_X) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_X,x
  tay
  // [87] cbm_plot::y#0 = stackidx(char,cbm_plot::OFFSET_STACK_Y) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_Y,x
  // [88] if(cbm_plot::x#0>=$28) goto cbm_plot::@return -- vbuyy_ge_vbuc1_then_la1 
  cpy #$28
  bcs __breturn
  // cbm_plot::@2
  // [89] if(cbm_plot::y#0>=$19) goto cbm_plot::@return -- vbuaa_ge_vbuc1_then_la1 
  cmp #$19
  bcs __breturn
  // cbm_plot::@1
  // [90] cbm_plot::$7 = (unsigned int)cbm_plot::y#0 -- vwuz1=_word_vbuaa 
  sta.z cbm_plot__7
  lda #0
  sta.z cbm_plot__7+1
  // [91] cbm_plot::$9 = cbm_plot::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z cbm_plot__7
  asl
  sta.z cbm_plot__9
  lda.z cbm_plot__7+1
  rol
  sta.z cbm_plot__9+1
  asl.z cbm_plot__9
  rol.z cbm_plot__9+1
  // [92] cbm_plot::$10 = cbm_plot::$9 + cbm_plot::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z cbm_plot__10
  adc.z cbm_plot__9
  sta.z cbm_plot__10
  lda.z cbm_plot__10+1
  adc.z cbm_plot__9+1
  sta.z cbm_plot__10+1
  // [93] cbm_plot::$4 = cbm_plot::$10 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z cbm_plot__4
  rol.z cbm_plot__4+1
  asl.z cbm_plot__4
  rol.z cbm_plot__4+1
  asl.z cbm_plot__4
  rol.z cbm_plot__4+1
  // [94] cbm_plot::$5 = $400 + cbm_plot::$4 -- vwuz1=vwuc1_plus_vwuz1 
  lda.z cbm_plot__5
  clc
  adc #<$400
  sta.z cbm_plot__5
  lda.z cbm_plot__5+1
  adc #>$400
  sta.z cbm_plot__5+1
  // [95] cbm_plot::$8 = (unsigned int)cbm_plot::x#0 -- vwuz1=_word_vbuyy 
  tya
  sta.z cbm_plot__8
  lda #0
  sta.z cbm_plot__8+1
  // [96] cbm_plot::screen_addr#0 = cbm_plot::$5 + cbm_plot::$8 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z screen_addr
  adc.z cbm_plot__5
  sta.z screen_addr
  lda.z screen_addr+1
  adc.z cbm_plot__5+1
  sta.z screen_addr+1
  // [97] *((char *)cbm_plot::screen_addr#0) = cbm_plot::c#0 -- _deref_pbuz1=vbuz2 
  // Plot the character
  lda.z c_1
  ldy #0
  sta (screen_addr),y
  // cbm_plot::@return
__breturn:
  // [98] return 
  rts
}

    // Exported Global Data

} // namespace
