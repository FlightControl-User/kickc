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
// __register(A) char get_random()
get_random: {

    // constants

    // variables

    // [96] get_random::$0 = lfsr#15 >> 2 -- vbuaa=vbuz1_ror_2 
  lda.z lfsr
  lsr
  lsr
  // [97] get_random::$1 = lfsr#15 ^ get_random::$0 -- vbuxx=vbuz1_bxor_vbuaa 
  eor.z lfsr
  tax
  // [98] get_random::$2 = lfsr#15 >> 3 -- vbuaa=vbuz1_ror_3 
  lda.z lfsr
  lsr
  lsr
  lsr
  // [99] get_random::$3 = get_random::$1 ^ get_random::$2 -- vbuxx=vbuxx_bxor_vbuaa 
  stx.z $ff
  eor.z $ff
  tax
  // [100] get_random::$4 = lfsr#15 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z lfsr
  lsr
  lsr
  lsr
  lsr
  // [101] get_random::$5 = get_random::$3 ^ get_random::$4 -- vbuaa=vbuxx_bxor_vbuaa 
  stx.z $ff
  eor.z $ff
  // [102] bit#0 = get_random::$5 & 1 -- vbuxx=vbuaa_band_vbuc1 
  ldx #1
  axs #0
  // [103] get_random::$7 = lfsr#15 >> 1 -- vbuyy=vbuz1_ror_1 
  lda.z lfsr
  lsr
  tay
  // [104] get_random::$8 = bit#0 << 7 -- vbuaa=vbuxx_rol_7 
  txa
  asl
  asl
  asl
  asl
  asl
  asl
  asl
  // [105] lfsr#16 = get_random::$7 | get_random::$8 -- vbuz1=vbuyy_bor_vbuaa 
  sty.z $ff
  ora.z $ff
  sta.z lfsr
  // [106] get_random::return#0 = lfsr#16 -- vbuaa=vbuz1 
  // get_random::@return
  // [107] return 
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

  .label i = $1a
    // [109] phi from delay to delay::@1 [phi:delay->delay::@1]
  // [109] phi delay::i#3 = 0 [phi:delay->delay::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // delay::@1
__b1:
  // [110] if(delay::i#3<delay::cycles#0) goto delay::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>cycles
  bcc __b2
  bne !+
  lda.z i
  cmp #<cycles
  bcc __b2
!:
  // delay::@return
  // [111] return 
  rts
  // delay::@2
__b2:
  // [112] delay::i#2 = ++ delay::i#3 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [109] phi from delay::@2 to delay::@1 [phi:delay::@2->delay::@1]
  // [109] phi delay::i#3 = delay::i#2 [phi:delay::@2->delay::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // snake_game
// void snake_game()
snake_game: {

    // constants

    // variables

  .label direction = $25
  .label i = $26
  .label i1 = $28
  .label new_direction = $2a
  .label snake_game__29 = $1a
  .label snake_game__39 = $2b
  .label snake_game__40 = $2d
  .label snake_game__41 = $2f
  .label snake_game__42 = $31
  .label snake_game__43 = $1a
  .label snake_game__44 = $33
  .label x = $35
  .label y = $36
    // [13] *snake_game::snake_x = $28/2 -- _deref_pbuc1=vbuc2 
  // Initial position of the snake
  lda #$28/2
  sta snake_x
  // [14] *snake_game::snake_y = $19/2 -- _deref_pbuc1=vbuc2 
  lda #$19/2
  sta snake_y
  // [15] cbm_plot::c = $51 -- vbuz1=vbuc1 
  lda #$51
  sta.z plot_lib.cbm_plot.c
  // [16] cbm_plot::x = $28/2 -- vbuz1=vbuc1 
  lda #$28/2
  sta.z plot_lib.cbm_plot.x
  // [17] cbm_plot::y = $19/2 -- vbuz1=vbuc1 
  lda #$19/2
  sta.z plot_lib.cbm_plot.y
  // [18] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [19] phi from snake_game to snake_game::@1 [phi:snake_game->snake_game::@1]
  // [19] phi snake_game::y#10 = $19/2 [phi:snake_game->snake_game::@1#0] -- vbuz1=vbuc1 
  lda #$19/2
  sta.z y
  // [19] phi snake_game::x#10 = $28/2 [phi:snake_game->snake_game::@1#1] -- vbuz1=vbuc1 
  lda #$28/2
  sta.z x
  // [19] phi snake_game::new_direction#4 = 0 [phi:snake_game->snake_game::@1#2] -- vbuz1=vbuc1 
  lda #0
  sta.z new_direction
  // [19] phi snake_game::direction#10 = 0 [phi:snake_game->snake_game::@1#3] -- vbuz1=vbuc1 
  sta.z direction
  // [19] phi length#18 = 1 [phi:snake_game->snake_game::@1#4] -- vbuz1=vbuc1 
  lda #1
  sta.z length
  // [19] phi step#15 = step#12 [phi:snake_game->snake_game::@1#5] -- register_copy 
  // [19] phi lfsr#26 = lfsr#0 [phi:snake_game->snake_game::@1#6] -- register_copy 
  // snake_game::@1
  // [20] phi from snake_game::@1 to snake_game::@2 [phi:snake_game::@1->snake_game::@2]
  // snake_game::@2
__b2:
  // [21] call get_random
  // [95] phi from snake_game::@2 to get_random [phi:snake_game::@2->get_random]
  // [95] phi lfsr#15 = lfsr#26 [phi:snake_game::@2->get_random#0] -- register_copy 
  jsr get_random
  // [22] get_random::return#2 = get_random::return#0
  // snake_game::@26
  // [23] snake_game::$1 = get_random::return#2
  // [24] snake_game::$2 = snake_game::$1 & $20-1 -- vbuaa=vbuaa_band_vbuc1 
  and #$20-1
  // [25] if(snake_game::$2>=$f+1) goto snake_game::@3 -- vbuaa_ge_vbuc1_then_la1 
  cmp #$f+1
  bcs __b3
  // snake_game::@28
  // [26] if(step#15>=3+1) goto snake_game::@21 -- vbuz1_ge_vbuc1_then_la1 
  lda.z step
  cmp #3+1
  bcc !__b21+
  jmp __b21
!__b21:
  // [27] phi from snake_game::@28 to snake_game::@3 [phi:snake_game::@28->snake_game::@3]
  // [27] phi from snake_game::@26 to snake_game::@3 [phi:snake_game::@26->snake_game::@3]
  // [27] phi step#1 = step#15 [phi:snake_game::@26->snake_game::@3#0] -- register_copy 
  // [27] phi lfsr#38 = lfsr#16 [phi:snake_game::@26->snake_game::@3#1] -- register_copy 
  // [27] phi snake_game::new_direction#17 = snake_game::new_direction#4 [phi:snake_game::@26->snake_game::@3#2] -- register_copy 
  // snake_game::@3
__b3:
  // [28] snake_game::$12 = snake_game::direction#10 + 2 -- vbuaa=vbuz1_plus_2 
  lda.z direction
  clc
  adc #2
  // [29] snake_game::$13 = snake_game::$12 & 3 -- vbuaa=vbuaa_band_vbuc1 
  and #3
  // [30] if(snake_game::$13==snake_game::new_direction#17) goto snake_game::@4 -- vbuaa_eq_vbuz1_then_la1 
  cmp.z new_direction
  beq __b4
  // snake_game::@22
  // [31] snake_game::direction#35 = snake_game::new_direction#17 -- vbuz1=vbuz2 
  lda.z new_direction
  sta.z direction
  // [32] phi from snake_game::@22 snake_game::@3 to snake_game::@4 [phi:snake_game::@22/snake_game::@3->snake_game::@4]
  // [32] phi snake_game::direction#22 = snake_game::direction#35 [phi:snake_game::@22/snake_game::@3->snake_game::@4#0] -- register_copy 
  // snake_game::@4
__b4:
  // [33] if(snake_game::direction#22==0) goto snake_game::@5 -- vbuz1_eq_0_then_la1 
  lda.z direction
  bne !__b5+
  jmp __b5
!__b5:
  // snake_game::@23
  // [34] if(snake_game::direction#22==1) goto snake_game::@6 -- vbuz1_eq_vbuc1_then_la1 
  // Move right
  lda #1
  cmp.z direction
  bne !__b6+
  jmp __b6
!__b6:
  // snake_game::@24
  // [35] if(snake_game::direction#22==2) goto snake_game::@7 -- vbuz1_eq_vbuc1_then_la1 
  // Move down
  lda #2
  cmp.z direction
  bne !__b7+
  jmp __b7
!__b7:
  // snake_game::@25
  // [36] if(snake_game::direction#22==3) goto snake_game::@8 -- vbuz1_eq_vbuc1_then_la1 
  // Move left
  lda #3
  cmp.z direction
  bne !__b8+
  jmp __b8
!__b8:
  // [37] phi from snake_game::@10 snake_game::@11 snake_game::@25 snake_game::@31 snake_game::@32 to snake_game::@9 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9]
  // [37] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9#0] -- register_copy 
  // [37] phi snake_game::x#18 = snake_game::x#4 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9#1] -- register_copy 
  jmp __b9
  // [37] phi from snake_game::@7 to snake_game::@9 [phi:snake_game::@7->snake_game::@9]
__b10:
  // [37] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@7->snake_game::@9#0] -- register_copy 
  // [37] phi snake_game::x#18 = $28-1 [phi:snake_game::@7->snake_game::@9#1] -- vbuz1=vbuc1 
  lda #$28-1
  sta.z x
  jmp __b9
  // [37] phi from snake_game::@8 to snake_game::@9 [phi:snake_game::@8->snake_game::@9]
__b11:
  // [37] phi snake_game::y#17 = $19-1 [phi:snake_game::@8->snake_game::@9#0] -- vbuz1=vbuc1 
  lda #$19-1
  sta.z y
  // [37] phi snake_game::x#18 = snake_game::x#10 [phi:snake_game::@8->snake_game::@9#1] -- register_copy 
  // snake_game::@9
__b9:
  // [38] phi from snake_game::@9 to snake_game::@12 [phi:snake_game::@9->snake_game::@12]
  // [38] phi snake_game::i#2 = 0 [phi:snake_game::@9->snake_game::@12#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
// Check for collision with itself
  // snake_game::@12
__b12:
  // [39] if(snake_game::i#2<length#18) goto snake_game::@13 -- vwuz1_lt_vbuz2_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp.z length
  bcs !__b13+
  jmp __b13
!__b13:
!:
  // snake_game::@14
  // [40] snake_game::i1#0 = (unsigned int)length#18 -- vwuz1=_word_vbuz2 
  lda.z length
  sta.z i1
  lda #0
  sta.z i1+1
  // [41] phi from snake_game::@14 snake_game::@17 to snake_game::@16 [phi:snake_game::@14/snake_game::@17->snake_game::@16]
__b14:
  // [41] phi snake_game::i1#2 = snake_game::i1#0 [phi:snake_game::@14/snake_game::@17->snake_game::@16#0] -- register_copy 
// Move the snake
  // snake_game::@16
  // [42] if(snake_game::i1#2>0) goto snake_game::@17 -- vwuz1_gt_0_then_la1 
  lda.z i1+1
  bne __b17
  lda.z i1
  bne __b17
!:
  // snake_game::@18
  // [43] *snake_game::snake_x = snake_game::x#18 -- _deref_pbuc1=vbuz1 
  lda.z x
  sta snake_x
  // [44] *snake_game::snake_y = snake_game::y#17 -- _deref_pbuc1=vbuz1 
  lda.z y
  sta snake_y
  // [45] cbm_plot::c = $51 -- vbuz1=vbuc1 
  // Plot the new head and clear the tail
  lda #$51
  sta.z plot_lib.cbm_plot.c
  // [46] cbm_plot::x = snake_game::x#18 -- vbuz1=vbuz2 
  lda.z x
  sta.z plot_lib.cbm_plot.x
  // [47] cbm_plot::y = snake_game::y#17 -- vbuz1=vbuz2 
  lda.z y
  sta.z plot_lib.cbm_plot.y
  // [48] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [49] cbm_plot::c = $20 -- vbuz1=vbuc1 
  lda #$20
  sta.z plot_lib.cbm_plot.c
  // [50] cbm_plot::x = snake_game::snake_x[length#18] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z length
  lda snake_x,y
  sta.z plot_lib.cbm_plot.x
  // [51] cbm_plot::y = snake_game::snake_y[length#18] -- vbuz1=pbuc1_derefidx_vbuz2 
  lda snake_y,y
  sta.z plot_lib.cbm_plot.y
  // [52] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [53] step#2 = ++ step#1 -- vbuz1=_inc_vbuz1 
  inc.z step
  // [54] snake_game::$33 = step#2 & 4-1 -- vbuxx=vbuz1_band_vbuc1 
  lda #4-1
  and.z step
  tax
  // [55] if(length#18>=$64) goto snake_game::@20 -- vbuz1_ge_vbuc1_then_la1 
  lda.z length
  cmp #$64
  bcs __b20
  // snake_game::@30
  // [56] if(snake_game::$33!=0) goto snake_game::@20 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b20
  // snake_game::@19
  // [57] length#1 = ++ length#18 -- vbuz1=_inc_vbuz1 
  inc.z length
  // [58] phi from snake_game::@18 snake_game::@19 to snake_game::@20 [phi:snake_game::@18/snake_game::@19->snake_game::@20]
  // [58] phi length#26 = length#18 [phi:snake_game::@18/snake_game::@19->snake_game::@20#0] -- register_copy 
  // [58] phi from snake_game::@30 to snake_game::@20 [phi:snake_game::@30->snake_game::@20]
  // snake_game::@20
__b20:
  // [59] call delay
  // [108] phi from snake_game::@20 to delay [phi:snake_game::@20->delay]
  jsr delay
  // [19] phi from snake_game::@20 to snake_game::@1 [phi:snake_game::@20->snake_game::@1]
  // [19] phi snake_game::y#10 = snake_game::y#17 [phi:snake_game::@20->snake_game::@1#0] -- register_copy 
  // [19] phi snake_game::x#10 = snake_game::x#18 [phi:snake_game::@20->snake_game::@1#1] -- register_copy 
  // [19] phi snake_game::new_direction#4 = snake_game::new_direction#17 [phi:snake_game::@20->snake_game::@1#2] -- register_copy 
  // [19] phi snake_game::direction#10 = snake_game::direction#22 [phi:snake_game::@20->snake_game::@1#3] -- register_copy 
  // [19] phi length#18 = length#26 [phi:snake_game::@20->snake_game::@1#4] -- register_copy 
  // [19] phi step#15 = step#2 [phi:snake_game::@20->snake_game::@1#5] -- register_copy 
  // [19] phi lfsr#26 = lfsr#38 [phi:snake_game::@20->snake_game::@1#6] -- register_copy 
  jmp __b2
  // snake_game::@17
__b17:
  // [60] snake_game::$29 = snake_game::i1#2 - 1 -- vwuz1=vwuz2_minus_1 
  lda.z i1
  sec
  sbc #1
  sta.z snake_game__29
  lda.z i1+1
  sbc #0
  sta.z snake_game__29+1
  // [61] snake_game::$41 = snake_game::snake_x + snake_game::$29 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z snake_game__29
  clc
  adc #<snake_x
  sta.z snake_game__41
  lda.z snake_game__29+1
  adc #>snake_x
  sta.z snake_game__41+1
  // [62] snake_game::$42 = snake_game::snake_x + snake_game::i1#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i1
  clc
  adc #<snake_x
  sta.z snake_game__42
  lda.z i1+1
  adc #>snake_x
  sta.z snake_game__42+1
  // [63] *snake_game::$42 = *snake_game::$41 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (snake_game__41),y
  sta (snake_game__42),y
  // [64] snake_game::$43 = snake_game::snake_y + snake_game::$29 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z snake_game__43
  clc
  adc #<snake_y
  sta.z snake_game__43
  lda.z snake_game__43+1
  adc #>snake_y
  sta.z snake_game__43+1
  // [65] snake_game::$44 = snake_game::snake_y + snake_game::i1#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i1
  clc
  adc #<snake_y
  sta.z snake_game__44
  lda.z i1+1
  adc #>snake_y
  sta.z snake_game__44+1
  // [66] *snake_game::$44 = *snake_game::$43 -- _deref_pbuz1=_deref_pbuz2 
  lda (snake_game__43),y
  sta (snake_game__44),y
  // [67] snake_game::i1#1 = -- snake_game::i1#2 -- vwuz1=_dec_vwuz1 
  lda.z i1
  bne !+
  dec.z i1+1
!:
  dec.z i1
  jmp __b14
  // snake_game::@13
__b13:
  // [68] snake_game::$39 = snake_game::snake_x + snake_game::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<snake_x
  sta.z snake_game__39
  lda.z i+1
  adc #>snake_x
  sta.z snake_game__39+1
  // [69] snake_game::$40 = snake_game::snake_y + snake_game::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<snake_y
  sta.z snake_game__40
  lda.z i+1
  adc #>snake_y
  sta.z snake_game__40+1
  // [70] if(*snake_game::$39!=snake_game::x#18) goto snake_game::@15 -- _deref_pbuz1_neq_vbuz2_then_la1 
  ldy #0
  lda (snake_game__39),y
  cmp.z x
  bne __b15
  // snake_game::@29
  // [71] if(*snake_game::$40==snake_game::y#17) goto snake_game::@return -- _deref_pbuz1_eq_vbuz2_then_la1 
  lda.z y
  cmp (snake_game__40),y
  beq __breturn
  // snake_game::@15
__b15:
  // [72] snake_game::i#1 = ++ snake_game::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [38] phi from snake_game::@15 to snake_game::@12 [phi:snake_game::@15->snake_game::@12]
  // [38] phi snake_game::i#2 = snake_game::i#1 [phi:snake_game::@15->snake_game::@12#0] -- register_copy 
  jmp __b12
  // snake_game::@return
__breturn:
  // [73] return 
  rts
  // snake_game::@8
__b8:
  // [74] if(snake_game::y#10==0) goto snake_game::@9 -- vbuz1_eq_0_then_la1 
  lda.z y
  bne !__b11+
  jmp __b11
!__b11:
  // snake_game::@11
  // [75] snake_game::y#4 = -- snake_game::y#10 -- vbuz1=_dec_vbuz1 
  dec.z y
  jmp __b9
  // snake_game::@7
__b7:
  // [76] if(snake_game::x#10==0) goto snake_game::@9 -- vbuz1_eq_0_then_la1 
  lda.z x
  bne !__b10+
  jmp __b10
!__b10:
  // snake_game::@10
  // [77] snake_game::x#4 = -- snake_game::x#10 -- vbuz1=_dec_vbuz1 
  dec.z x
  jmp __b9
  // snake_game::@6
__b6:
  // [78] snake_game::y#1 = ++ snake_game::y#10 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [79] if(snake_game::y#1<$19) goto snake_game::@32 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcs !__b9+
  jmp __b9
!__b9:
  // [37] phi from snake_game::@6 to snake_game::@9 [phi:snake_game::@6->snake_game::@9]
  // [37] phi snake_game::y#17 = 0 [phi:snake_game::@6->snake_game::@9#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [37] phi snake_game::x#18 = snake_game::x#10 [phi:snake_game::@6->snake_game::@9#1] -- register_copy 
  jmp __b9
  // [80] phi from snake_game::@6 to snake_game::@32 [phi:snake_game::@6->snake_game::@32]
  // snake_game::@32
  // snake_game::@5
__b5:
  // [81] snake_game::x#1 = ++ snake_game::x#10 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [82] if(snake_game::x#1<$28) goto snake_game::@31 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcs !__b9+
  jmp __b9
!__b9:
  // [37] phi from snake_game::@5 to snake_game::@9 [phi:snake_game::@5->snake_game::@9]
  // [37] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@5->snake_game::@9#0] -- register_copy 
  // [37] phi snake_game::x#18 = 0 [phi:snake_game::@5->snake_game::@9#1] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  jmp __b9
  // [83] phi from snake_game::@5 to snake_game::@31 [phi:snake_game::@5->snake_game::@31]
  // snake_game::@31
  // [84] phi from snake_game::@28 to snake_game::@21 [phi:snake_game::@28->snake_game::@21]
  // snake_game::@21
__b21:
  // [85] call get_random
  // [95] phi from snake_game::@21 to get_random [phi:snake_game::@21->get_random]
  // [95] phi lfsr#15 = lfsr#16 [phi:snake_game::@21->get_random#0] -- register_copy 
  jsr get_random
  // [86] get_random::return#3 = get_random::return#0
  // snake_game::@27
  // [87] snake_game::$7 = get_random::return#3
  // [88] snake_game::new_direction#1 = snake_game::$7 & 3 -- vbuz1=vbuaa_band_vbuc1 
  and #3
  sta.z new_direction
  // [89] snake_game::$9 = snake_game::new_direction#1 + $30 -- vbuxx=vbuz1_plus_vbuc1 
  lax.z new_direction
  axs #-[$30]
  // [90] cbm_plot::c = snake_game::$9 -- vbuz1=vbuxx 
  stx.z plot_lib.cbm_plot.c
  // [91] cbm_plot::x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z plot_lib.cbm_plot.x
  // [92] cbm_plot::y = 0 -- vbuz1=vbuc1 
  sta.z plot_lib.cbm_plot.y
  // [93] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [94] call get_random_seed
  jsr get_random_seed
  // [27] phi from snake_game::@27 to snake_game::@3 [phi:snake_game::@27->snake_game::@3]
  // [27] phi step#1 = 0 [phi:snake_game::@27->snake_game::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z step
  // [27] phi lfsr#38 = lfsr#0 [phi:snake_game::@27->snake_game::@3#1] -- register_copy 
  // [27] phi snake_game::new_direction#17 = snake_game::new_direction#1 [phi:snake_game::@27->snake_game::@3#2] -- register_copy 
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
  // [5] callexecute cbm_clear  -- call_var_near 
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

  .label screen_addr = $37
  .label y = $39
    // [92] phi from cbm_clear to cbm_clear::@1 [phi:cbm_clear->cbm_clear::@1]
  // [92] phi cbm_clear::screen_addr#4 = (char *) 1024 [phi:cbm_clear->cbm_clear::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen_addr
  lda #>$400
  sta.z screen_addr+1
  // [92] phi cbm_clear::y#3 = 0 [phi:cbm_clear->cbm_clear::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // cbm_clear::@1
__b1:
  // [93] if(cbm_clear::y#3<$19) goto cbm_clear::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcc __b4
  // cbm_clear::@return
  // [94] return 
  rts
  // [95] phi from cbm_clear::@1 to cbm_clear::@2 [phi:cbm_clear::@1->cbm_clear::@2]
__b4:
  // [95] phi cbm_clear::screen_addr#2 = cbm_clear::screen_addr#4 [phi:cbm_clear::@1->cbm_clear::@2#0] -- register_copy 
  // [95] phi cbm_clear::x#3 = 0 [phi:cbm_clear::@1->cbm_clear::@2#1] -- vbuxx=vbuc1 
  ldx #0
  // cbm_clear::@2
__b2:
  // [96] if(cbm_clear::x#3<$28) goto cbm_clear::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b3
  // cbm_clear::@4
  // [97] cbm_clear::y#2 = ++ cbm_clear::y#3 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [92] phi from cbm_clear::@4 to cbm_clear::@1 [phi:cbm_clear::@4->cbm_clear::@1]
  // [92] phi cbm_clear::screen_addr#4 = cbm_clear::screen_addr#2 [phi:cbm_clear::@4->cbm_clear::@1#0] -- register_copy 
  // [92] phi cbm_clear::y#3 = cbm_clear::y#2 [phi:cbm_clear::@4->cbm_clear::@1#1] -- register_copy 
  jmp __b1
  // cbm_clear::@3
__b3:
  // [98] *cbm_clear::screen_addr#2 = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen_addr),y
  // [99] cbm_clear::screen_addr#1 = ++ cbm_clear::screen_addr#2 -- pbuz1=_inc_pbuz1 
  inc.z screen_addr
  bne !+
  inc.z screen_addr+1
!:
  // [100] cbm_clear::x#2 = ++ cbm_clear::x#3 -- vbuxx=_inc_vbuxx 
  inx
  // [95] phi from cbm_clear::@3 to cbm_clear::@2 [phi:cbm_clear::@3->cbm_clear::@2]
  // [95] phi cbm_clear::screen_addr#2 = cbm_clear::screen_addr#1 [phi:cbm_clear::@3->cbm_clear::@2#0] -- register_copy 
  // [95] phi cbm_clear::x#3 = cbm_clear::x#2 [phi:cbm_clear::@3->cbm_clear::@2#1] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // cbm_plot
// Function to plot a character on the screen at (x, y)
// void plot_lib.cbm_plot(__zp($39) char c, __zp($32) char x, __zp($2f) char y)
cbm_plot: {

    // constants

    // variables

  .label c = $1c
  .label cbm_plot__10 = $1d
  .label cbm_plot__4 = $1d
  .label cbm_plot__5 = $1d
  .label cbm_plot__7 = $1d
  .label cbm_plot__8 = $1f
  .label cbm_plot__9 = $21
  .label screen_addr = $1f
  .label x = $23
  .label y = $24
    // [80] if(cbm_plot::x>=$28) goto cbm_plot::@return -- vbuz1_ge_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcs __breturn
  // cbm_plot::@2
  // [81] if(cbm_plot::y>=$19) goto cbm_plot::@return -- vbuz1_ge_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcs __breturn
  // cbm_plot::@1
  // [82] cbm_plot::$7 = (unsigned int)cbm_plot::y -- vwuz1=_word_vbuz2 
  sta.z cbm_plot__7
  lda #0
  sta.z cbm_plot__7+1
  // [83] cbm_plot::$9 = cbm_plot::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z cbm_plot__7
  asl
  sta.z cbm_plot__9
  lda.z cbm_plot__7+1
  rol
  sta.z cbm_plot__9+1
  asl.z cbm_plot__9
  rol.z cbm_plot__9+1
  // [84] cbm_plot::$10 = cbm_plot::$9 + cbm_plot::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z cbm_plot__10
  adc.z cbm_plot__9
  sta.z cbm_plot__10
  lda.z cbm_plot__10+1
  adc.z cbm_plot__9+1
  sta.z cbm_plot__10+1
  // [85] cbm_plot::$4 = cbm_plot::$10 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z cbm_plot__4
  rol.z cbm_plot__4+1
  asl.z cbm_plot__4
  rol.z cbm_plot__4+1
  asl.z cbm_plot__4
  rol.z cbm_plot__4+1
  // [86] cbm_plot::$5 = $400 + cbm_plot::$4 -- vwuz1=vwuc1_plus_vwuz1 
  lda.z cbm_plot__5
  clc
  adc #<$400
  sta.z cbm_plot__5
  lda.z cbm_plot__5+1
  adc #>$400
  sta.z cbm_plot__5+1
  // [87] cbm_plot::$8 = (unsigned int)cbm_plot::x -- vwuz1=_word_vbuz2 
  lda.z x
  sta.z cbm_plot__8
  lda #0
  sta.z cbm_plot__8+1
  // [88] cbm_plot::screen_addr#0 = cbm_plot::$5 + cbm_plot::$8 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z screen_addr
  adc.z cbm_plot__5
  sta.z screen_addr
  lda.z screen_addr+1
  adc.z cbm_plot__5+1
  sta.z screen_addr+1
  // [89] *((char *)cbm_plot::screen_addr#0) = cbm_plot::c -- _deref_pbuz1=vbuz2 
  // Plot the character
  lda.z c
  ldy #0
  sta (screen_addr),y
  // cbm_plot::@return
__breturn:
  // [90] return 
  rts
}

    // Exported Global Data

} // namespace
