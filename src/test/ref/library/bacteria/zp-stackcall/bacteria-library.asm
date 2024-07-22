  // Commodore 64 PRG executable file
.file [name="bacteria-rand.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants
  // Define the memory array starting at 0x8000
  .label memory = $400

    // variables

    // code segment
.segment Code
  // initialize_grid
// void initialize_grid()
initialize_grid: {

    // constants

    // variables

  .label i = $12
  .label initialize_grid__1 = 4
  .label initialize_grid__5 = $42
  .label initialize_grid__6 = $44
  .label initialize_grid__7 = $16
  .label r = 4
    // [41] phi from initialize_grid to initialize_grid::@1 [phi:initialize_grid->initialize_grid::@1]
  // [41] phi initialize_grid::i#2 = 0 [phi:initialize_grid->initialize_grid::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // initialize_grid::@1
__b1:
  // [42] if(initialize_grid::i#2<(unsigned int)$20*$18) goto initialize_grid::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$20*$18
  bcc __b2
  bne !+
  lda.z i
  cmp #<$20*$18
  bcc __b2
!:
  // initialize_grid::@return
  // [43] return 
  rts
  // [44] phi from initialize_grid::@1 to initialize_grid::@2 [phi:initialize_grid::@1->initialize_grid::@2]
  // initialize_grid::@2
__b2:
  // [45] callexecute rand  -- call_var_near 
  jsr bacteria_rand.rand
  // [46] initialize_grid::$1 = rand::return -- vwuz1=vwuz2 
  lda.z bacteria_rand.rand.return
  sta.z initialize_grid__1
  lda.z bacteria_rand.rand.return+1
  sta.z initialize_grid__1+1
  // [47] initialize_grid::r#0 = initialize_grid::$1 & 3 -- vwuz1=vwuz1_band_vbuc1 
  lda #3
  and.z r
  sta.z r
  lda #0
  sta.z r+1
  // [48] if(initialize_grid::r#0==0) goto initialize_grid::@3 -- vwuz1_eq_0_then_la1 
  lda.z r
  ora.z r+1
  beq __b3
  // initialize_grid::@6
  // [49] if(initialize_grid::r#0==1) goto initialize_grid::@4 -- vwuz1_eq_vbuc1_then_la1 
  lda.z r+1
  bne !+
  lda.z r
  cmp #1
  beq __b4
!:
  // initialize_grid::@7
  // [50] initialize_grid::$7 = grid + initialize_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<grid
  sta.z initialize_grid__7
  lda.z i+1
  adc #>grid
  sta.z initialize_grid__7+1
  // [51] *initialize_grid::$7 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (initialize_grid__7),y
  // initialize_grid::@5
__b5:
  // [52] initialize_grid::i#1 = ++ initialize_grid::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [41] phi from initialize_grid::@5 to initialize_grid::@1 [phi:initialize_grid::@5->initialize_grid::@1]
  // [41] phi initialize_grid::i#2 = initialize_grid::i#1 [phi:initialize_grid::@5->initialize_grid::@1#0] -- register_copy 
  jmp __b1
  // initialize_grid::@4
__b4:
  // [53] initialize_grid::$6 = grid + initialize_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<grid
  sta.z initialize_grid__6
  lda.z i+1
  adc #>grid
  sta.z initialize_grid__6+1
  // [54] *initialize_grid::$6 = 2 -- _deref_pbuz1=vbuc1 
  lda #2
  ldy #0
  sta (initialize_grid__6),y
  jmp __b5
  // initialize_grid::@3
__b3:
  // [55] initialize_grid::$5 = grid + initialize_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<grid
  sta.z initialize_grid__5
  lda.z i+1
  adc #>grid
  sta.z initialize_grid__5+1
  // [56] *initialize_grid::$5 = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  ldy #0
  sta (initialize_grid__5),y
  jmp __b5
}

    // code segment
.segment Code
  // debug_print_grid
// void debug_print_grid()
debug_print_grid: {

    // constants

    // variables

  .label debug_print_grid__12 = $40
  .label debug_print_grid__13 = $3e
  .label debug_print_grid__14 = $18
  .label debug_print_grid__15 = $42
  .label debug_print_grid__16 = $16
  .label debug_print_grid__17 = $44
  .label debug_print_grid__2 = $3e
  .label i = $47
  .label index = $3e
  .label screen_index = $e
  .label x = $14
  .label x1 = 4
  .label y = $12
    // [58] phi from debug_print_grid to debug_print_grid::@1 [phi:debug_print_grid->debug_print_grid::@1]
  // [58] phi debug_print_grid::screen_index#17 = 0 [phi:debug_print_grid->debug_print_grid::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z screen_index
  sta.z screen_index+1
  // [58] phi debug_print_grid::y#2 = 0 [phi:debug_print_grid->debug_print_grid::@1#1] -- vwuz1=vwuc1 
  sta.z y
  sta.z y+1
  // debug_print_grid::@1
__b1:
  // [59] if(debug_print_grid::y#2<$18) goto debug_print_grid::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z y+1
  bne !+
  lda.z y
  cmp #$18
  bcc __b7
!:
  // [60] phi from debug_print_grid::@1 to debug_print_grid::@14 [phi:debug_print_grid::@1->debug_print_grid::@14]
  // [60] phi debug_print_grid::i#2 = 0 [phi:debug_print_grid::@1->debug_print_grid::@14#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
// Copy the screen buffer to the simulated memory starting at 0x8000
  // debug_print_grid::@14
__b14:
  // [61] if(debug_print_grid::i#2<(unsigned int)$28*$18) goto debug_print_grid::@15 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$28*$18
  bcc __b15
  bne !+
  lda.z i
  cmp #<$28*$18
  bcc __b15
!:
  // debug_print_grid::@return
  // [62] return 
  rts
  // debug_print_grid::@15
__b15:
  // [63] debug_print_grid::$16 = screen + debug_print_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<screen
  sta.z debug_print_grid__16
  lda.z i+1
  adc #>screen
  sta.z debug_print_grid__16+1
  // [64] debug_print_grid::$17 = memory + debug_print_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<memory
  sta.z debug_print_grid__17
  lda.z i+1
  adc #>memory
  sta.z debug_print_grid__17+1
  // [65] *debug_print_grid::$17 = *debug_print_grid::$16 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (debug_print_grid__16),y
  sta (debug_print_grid__17),y
  // [66] debug_print_grid::i#1 = ++ debug_print_grid::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [60] phi from debug_print_grid::@15 to debug_print_grid::@14 [phi:debug_print_grid::@15->debug_print_grid::@14]
  // [60] phi debug_print_grid::i#2 = debug_print_grid::i#1 [phi:debug_print_grid::@15->debug_print_grid::@14#0] -- register_copy 
  jmp __b14
  // [67] phi from debug_print_grid::@1 to debug_print_grid::@2 [phi:debug_print_grid::@1->debug_print_grid::@2]
__b7:
  // [67] phi debug_print_grid::screen_index#11 = debug_print_grid::screen_index#17 [phi:debug_print_grid::@1->debug_print_grid::@2#0] -- register_copy 
  // [67] phi debug_print_grid::x#10 = 0 [phi:debug_print_grid::@1->debug_print_grid::@2#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z x
  sta.z x+1
  // debug_print_grid::@2
__b2:
  // [68] if(debug_print_grid::x#10<$20) goto debug_print_grid::@3 -- vwuz1_lt_vbuc1_then_la1 
  lda.z x+1
  bne !+
  lda.z x
  cmp #$20
  bcc __b3
!:
  // [69] phi from debug_print_grid::@2 to debug_print_grid::@9 [phi:debug_print_grid::@2->debug_print_grid::@9]
  // [69] phi debug_print_grid::screen_index#10 = debug_print_grid::screen_index#11 [phi:debug_print_grid::@2->debug_print_grid::@9#0] -- register_copy 
  // [69] phi debug_print_grid::x1#2 = $20 [phi:debug_print_grid::@2->debug_print_grid::@9#1] -- vwuz1=vwuc1 
  lda #<$20
  sta.z x1
  lda #>$20
  sta.z x1+1
// Fill the remaining part of the screen row with spaces for alignment
  // debug_print_grid::@9
__b9:
  // [70] if(debug_print_grid::x1#2<$28) goto debug_print_grid::@10 -- vwuz1_lt_vbuc1_then_la1 
  lda.z x1+1
  bne !+
  lda.z x1
  cmp #$28
  bcc __b10
!:
  // debug_print_grid::@11
  // [71] debug_print_grid::y#1 = ++ debug_print_grid::y#2 -- vwuz1=_inc_vwuz1 
  inc.z y
  bne !+
  inc.z y+1
!:
  // [58] phi from debug_print_grid::@11 to debug_print_grid::@1 [phi:debug_print_grid::@11->debug_print_grid::@1]
  // [58] phi debug_print_grid::screen_index#17 = debug_print_grid::screen_index#10 [phi:debug_print_grid::@11->debug_print_grid::@1#0] -- register_copy 
  // [58] phi debug_print_grid::y#2 = debug_print_grid::y#1 [phi:debug_print_grid::@11->debug_print_grid::@1#1] -- register_copy 
  jmp __b1
  // debug_print_grid::@10
__b10:
  // [72] if(debug_print_grid::screen_index#10>=(unsigned int)$28*$18) goto debug_print_grid::@12 -- vwuz1_ge_vwuc1_then_la1 
  lda.z screen_index+1
  cmp #>$28*$18
  bcc !+
  bne __b12
  lda.z screen_index
  cmp #<$28*$18
  bcs __b12
!:
  // debug_print_grid::@13
  // [73] debug_print_grid::$15 = screen + debug_print_grid::screen_index#10 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z screen_index
  clc
  adc #<screen
  sta.z debug_print_grid__15
  lda.z screen_index+1
  adc #>screen
  sta.z debug_print_grid__15+1
  // [74] *debug_print_grid::$15 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (debug_print_grid__15),y
  // [75] debug_print_grid::screen_index#2 = ++ debug_print_grid::screen_index#10 -- vwuz1=_inc_vwuz1 
  inc.z screen_index
  bne !+
  inc.z screen_index+1
!:
  // [76] phi from debug_print_grid::@10 debug_print_grid::@13 to debug_print_grid::@12 [phi:debug_print_grid::@10/debug_print_grid::@13->debug_print_grid::@12]
  // [76] phi debug_print_grid::screen_index#13 = debug_print_grid::screen_index#10 [phi:debug_print_grid::@10/debug_print_grid::@13->debug_print_grid::@12#0] -- register_copy 
  // debug_print_grid::@12
__b12:
  // [77] debug_print_grid::x1#1 = ++ debug_print_grid::x1#2 -- vwuz1=_inc_vwuz1 
  inc.z x1
  bne !+
  inc.z x1+1
!:
  // [69] phi from debug_print_grid::@12 to debug_print_grid::@9 [phi:debug_print_grid::@12->debug_print_grid::@9]
  // [69] phi debug_print_grid::screen_index#10 = debug_print_grid::screen_index#13 [phi:debug_print_grid::@12->debug_print_grid::@9#0] -- register_copy 
  // [69] phi debug_print_grid::x1#2 = debug_print_grid::x1#1 [phi:debug_print_grid::@12->debug_print_grid::@9#1] -- register_copy 
  jmp __b9
  // debug_print_grid::@3
__b3:
  // [78] debug_print_grid::$2 = debug_print_grid::y#2 << 5 -- vwuz1=vwuz2_rol_5 
  lda.z y
  asl
  sta.z debug_print_grid__2
  lda.z y+1
  rol
  sta.z debug_print_grid__2+1
  asl.z debug_print_grid__2
  rol.z debug_print_grid__2+1
  asl.z debug_print_grid__2
  rol.z debug_print_grid__2+1
  asl.z debug_print_grid__2
  rol.z debug_print_grid__2+1
  asl.z debug_print_grid__2
  rol.z debug_print_grid__2+1
  // [79] debug_print_grid::index#0 = debug_print_grid::$2 + debug_print_grid::x#10 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z index
  adc.z x
  sta.z index
  lda.z index+1
  adc.z x+1
  sta.z index+1
  // [80] debug_print_grid::$12 = grid + debug_print_grid::index#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z index
  clc
  adc #<grid
  sta.z debug_print_grid__12
  lda.z index+1
  adc #>grid
  sta.z debug_print_grid__12+1
  // [81] if(*debug_print_grid::$12==1) goto debug_print_grid::@5 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #1
  ldy #0
  cmp (debug_print_grid__12),y
  beq __b8
  // debug_print_grid::@7
  // [82] debug_print_grid::$13 = grid + debug_print_grid::index#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z debug_print_grid__13
  clc
  adc #<grid
  sta.z debug_print_grid__13
  lda.z debug_print_grid__13+1
  adc #>grid
  sta.z debug_print_grid__13+1
  // [83] if(*debug_print_grid::$13==2) goto debug_print_grid::@4 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #2
  cmp (debug_print_grid__13),y
  beq __b4
  // [85] phi from debug_print_grid::@7 to debug_print_grid::@5 [phi:debug_print_grid::@7->debug_print_grid::@5]
  // [85] phi debug_print_grid::c#4 = '.' [phi:debug_print_grid::@7->debug_print_grid::@5#0] -- vbuxx=vbuc1 
  ldx #'.'
  jmp __b5
  // [84] phi from debug_print_grid::@7 to debug_print_grid::@4 [phi:debug_print_grid::@7->debug_print_grid::@4]
  // debug_print_grid::@4
__b4:
  // [85] phi from debug_print_grid::@4 to debug_print_grid::@5 [phi:debug_print_grid::@4->debug_print_grid::@5]
  // [85] phi debug_print_grid::c#4 = 'x' [phi:debug_print_grid::@4->debug_print_grid::@5#0] -- vbuxx=vbuc1 
  ldx #'x'
  jmp __b5
  // [85] phi from debug_print_grid::@3 to debug_print_grid::@5 [phi:debug_print_grid::@3->debug_print_grid::@5]
__b8:
  // [85] phi debug_print_grid::c#4 = 'o' [phi:debug_print_grid::@3->debug_print_grid::@5#0] -- vbuxx=vbuc1 
  ldx #'o'
  // debug_print_grid::@5
__b5:
  // [86] if(debug_print_grid::screen_index#11>=(unsigned int)$28*$18) goto debug_print_grid::@6 -- vwuz1_ge_vwuc1_then_la1 
  lda.z screen_index+1
  cmp #>$28*$18
  bcc !+
  bne __b6
  lda.z screen_index
  cmp #<$28*$18
  bcs __b6
!:
  // debug_print_grid::@8
  // [87] debug_print_grid::$14 = screen + debug_print_grid::screen_index#11 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z screen_index
  clc
  adc #<screen
  sta.z debug_print_grid__14
  lda.z screen_index+1
  adc #>screen
  sta.z debug_print_grid__14+1
  // [88] *debug_print_grid::$14 = debug_print_grid::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (debug_print_grid__14),y
  // [89] debug_print_grid::screen_index#1 = ++ debug_print_grid::screen_index#11 -- vwuz1=_inc_vwuz1 
  inc.z screen_index
  bne !+
  inc.z screen_index+1
!:
  // [90] phi from debug_print_grid::@5 debug_print_grid::@8 to debug_print_grid::@6 [phi:debug_print_grid::@5/debug_print_grid::@8->debug_print_grid::@6]
  // [90] phi debug_print_grid::screen_index#16 = debug_print_grid::screen_index#11 [phi:debug_print_grid::@5/debug_print_grid::@8->debug_print_grid::@6#0] -- register_copy 
  // debug_print_grid::@6
__b6:
  // [91] debug_print_grid::x#1 = ++ debug_print_grid::x#10 -- vwuz1=_inc_vwuz1 
  inc.z x
  bne !+
  inc.z x+1
!:
  // [67] phi from debug_print_grid::@6 to debug_print_grid::@2 [phi:debug_print_grid::@6->debug_print_grid::@2]
  // [67] phi debug_print_grid::screen_index#11 = debug_print_grid::screen_index#16 [phi:debug_print_grid::@6->debug_print_grid::@2#0] -- register_copy 
  // [67] phi debug_print_grid::x#10 = debug_print_grid::x#1 [phi:debug_print_grid::@6->debug_print_grid::@2#1] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // wrap_y
// __zp($b) unsigned int wrap_y(__zp($b) unsigned int y)
wrap_y: {

    // constants

    // variables

  .label return = 4
  .label y = 4
    // [199] if(wrap_y::y#0<$18) goto wrap_y::@return -- vwuz1_lt_vbuc1_then_la1 
  lda.z y+1
  bne !+
  lda.z y
  cmp #$18
  bcc __breturn
!:
  // wrap_y::@1
  // [200] wrap_y::return#1 = wrap_y::y#0 - $18 -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z return
  sbc #$18
  sta.z return
  lda.z return+1
  sbc #0
  sta.z return+1
  // [201] phi from wrap_y wrap_y::@1 to wrap_y::@return [phi:wrap_y/wrap_y::@1->wrap_y::@return]
  // [201] phi wrap_y::return#2 = wrap_y::y#0 [phi:wrap_y/wrap_y::@1->wrap_y::@return#0] -- register_copy 
  // wrap_y::@return
__breturn:
  // [202] return 
  rts
}

    // code segment
.segment Code
  // count_neighbors
// __zp(9) unsigned int count_neighbors(__zp($23) unsigned int index)
count_neighbors: {

    // constants

    // variables

  .label count = $e
  .label count_neighbors__10 = $10
  .label count_neighbors__13 = 4
  .label count_neighbors__16 = 4
  .label count_neighbors__23 = $10
  .label count_neighbors__9 = $10
  .label i = $12
  .label index = $14
  .label j = $16
  .label neighbor_index = $10
  .label nx = $10
  .label ny = 4
  .label return = $e
  .label x = $18
  .label y = $1a
    // [171] count_neighbors::x#0 = count_neighbors::index#0 & $20-1 -- vwuz1=vwuz2_band_vbuc1 
  lda #$20-1
  and.z index
  sta.z x
  lda #0
  sta.z x+1
  // [172] count_neighbors::y#0 = count_neighbors::index#0 >> 5 -- vwuz1=vwuz2_ror_5 
  lda.z index+1
  lsr
  sta.z y+1
  lda.z index
  ror
  sta.z y
  lsr.z y+1
  ror.z y
  lsr.z y+1
  ror.z y
  lsr.z y+1
  ror.z y
  lsr.z y+1
  ror.z y
  // [173] phi from count_neighbors to count_neighbors::@1 [phi:count_neighbors->count_neighbors::@1]
  // [173] phi count_neighbors::count#10 = 0 [phi:count_neighbors->count_neighbors::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z count
  sta.z count+1
  // [173] phi count_neighbors::i#2 = 0 [phi:count_neighbors->count_neighbors::@1#1] -- vwsz1=vwsc1 
  sta.z i
  sta.z i+1
  // count_neighbors::@1
__b1:
  // [174] if(count_neighbors::i#2<3) goto count_neighbors::@2 -- vwsz1_lt_vwuc1_then_la1 
  lda.z i+1
  bmi __b4
  cmp #>3
  bcc __b4
  bne !+
  lda.z i
  cmp #<3
  bcc __b4
!:
  // count_neighbors::@return
  // [175] return 
  rts
  // [176] phi from count_neighbors::@1 to count_neighbors::@2 [phi:count_neighbors::@1->count_neighbors::@2]
__b4:
  // [176] phi count_neighbors::count#3 = count_neighbors::count#10 [phi:count_neighbors::@1->count_neighbors::@2#0] -- register_copy 
  // [176] phi count_neighbors::j#2 = 0 [phi:count_neighbors::@1->count_neighbors::@2#1] -- vwsz1=vwsc1 
  lda #<0
  sta.z j
  sta.z j+1
  // count_neighbors::@2
__b2:
  // [177] if(count_neighbors::j#2<3) goto count_neighbors::@3 -- vwsz1_lt_vwuc1_then_la1 
  lda.z j+1
  bmi __b3
  cmp #>3
  bcc __b3
  bne !+
  lda.z j
  cmp #<3
  bcc __b3
!:
  // count_neighbors::@4
  // [178] count_neighbors::i#1 = ++ count_neighbors::i#2 -- vwsz1=_inc_vwsz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [173] phi from count_neighbors::@4 to count_neighbors::@1 [phi:count_neighbors::@4->count_neighbors::@1]
  // [173] phi count_neighbors::count#10 = count_neighbors::count#3 [phi:count_neighbors::@4->count_neighbors::@1#0] -- register_copy 
  // [173] phi count_neighbors::i#2 = count_neighbors::i#1 [phi:count_neighbors::@4->count_neighbors::@1#1] -- register_copy 
  jmp __b1
  // count_neighbors::@3
__b3:
  // [179] if(count_neighbors::i#2!=1) goto count_neighbors::@5 -- vwsz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>1
  bne __b5
  lda.z i
  cmp #<1
  bne __b5
  // count_neighbors::@9
  // [180] if(count_neighbors::j#2==1) goto count_neighbors::@6 -- vwsz1_eq_vwsc1_then_la1 
  lda.z j
  cmp #<1
  bne !+
  lda.z j+1
  cmp #>1
  beq __b6
!:
  // count_neighbors::@5
__b5:
  // [181] count_neighbors::$9 = count_neighbors::x#0 + count_neighbors::i#2 -- vwuz1=vwuz2_plus_vwsz3 
  lda.z x
  clc
  adc.z i
  sta.z count_neighbors__9
  lda.z x+1
  adc.z i+1
  sta.z count_neighbors__9+1
  // [182] count_neighbors::$10 = count_neighbors::$9 + -1+$20 -- vwuz1=vwuz1_plus_vbuc1 
  lda #-1+$20
  clc
  adc.z count_neighbors__10
  sta.z count_neighbors__10
  bcc !+
  inc.z count_neighbors__10+1
!:
  // [183] count_neighbors::nx#0 = count_neighbors::$10 & $20-1 -- vwuz1=vwuz1_band_vbuc1 
  lda #$20-1
  and.z nx
  sta.z nx
  lda #0
  sta.z nx+1
  // [184] count_neighbors::$13 = count_neighbors::y#0 + count_neighbors::j#2 -- vwuz1=vwuz2_plus_vwsz3 
  lda.z y
  clc
  adc.z j
  sta.z count_neighbors__13
  lda.z y+1
  adc.z j+1
  sta.z count_neighbors__13+1
  // [185] wrap_y::y#0 = count_neighbors::$13 + -1+$18 -- vwuz1=vwuz1_plus_vbuc1 
  lda #-1+$18
  clc
  adc.z wrap_y.y
  sta.z wrap_y.y
  bcc !+
  inc.z wrap_y.y+1
!:
  // [186] call wrap_y
  jsr wrap_y
  // [187] wrap_y::return#3 = wrap_y::return#2
  // count_neighbors::@8
  // [188] count_neighbors::ny#0 = wrap_y::return#3
  // [189] count_neighbors::$16 = count_neighbors::ny#0 << 5 -- vwuz1=vwuz1_rol_5 
  asl.z count_neighbors__16
  rol.z count_neighbors__16+1
  asl.z count_neighbors__16
  rol.z count_neighbors__16+1
  asl.z count_neighbors__16
  rol.z count_neighbors__16+1
  asl.z count_neighbors__16
  rol.z count_neighbors__16+1
  asl.z count_neighbors__16
  rol.z count_neighbors__16+1
  // [190] count_neighbors::neighbor_index#0 = count_neighbors::$16 + count_neighbors::nx#0 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z neighbor_index
  adc.z count_neighbors__16
  sta.z neighbor_index
  lda.z neighbor_index+1
  adc.z count_neighbors__16+1
  sta.z neighbor_index+1
  // [191] count_neighbors::$23 = grid + count_neighbors::neighbor_index#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z count_neighbors__23
  clc
  adc #<grid
  sta.z count_neighbors__23
  lda.z count_neighbors__23+1
  adc #>grid
  sta.z count_neighbors__23+1
  // [192] if(*count_neighbors::$23==1) goto count_neighbors::@7 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #1
  ldy #0
  cmp (count_neighbors__23),y
  beq __b7
  // count_neighbors::@10
  // [193] if(*count_neighbors::$23!=2) goto count_neighbors::@6 -- _deref_pbuz1_neq_vbuc1_then_la1 
  lda (count_neighbors__23),y
  cmp #2
  bne __b6
  // count_neighbors::@7
__b7:
  // [194] count_neighbors::count#1 = ++ count_neighbors::count#3 -- vwuz1=_inc_vwuz1 
  inc.z count
  bne !+
  inc.z count+1
!:
  // [195] phi from count_neighbors::@10 count_neighbors::@7 count_neighbors::@9 to count_neighbors::@6 [phi:count_neighbors::@10/count_neighbors::@7/count_neighbors::@9->count_neighbors::@6]
  // [195] phi count_neighbors::count#11 = count_neighbors::count#3 [phi:count_neighbors::@10/count_neighbors::@7/count_neighbors::@9->count_neighbors::@6#0] -- register_copy 
  // count_neighbors::@6
__b6:
  // [196] count_neighbors::j#1 = ++ count_neighbors::j#2 -- vwsz1=_inc_vwsz1 
  inc.z j
  bne !+
  inc.z j+1
!:
  // [176] phi from count_neighbors::@6 to count_neighbors::@2 [phi:count_neighbors::@6->count_neighbors::@2]
  // [176] phi count_neighbors::count#3 = count_neighbors::count#11 [phi:count_neighbors::@6->count_neighbors::@2#0] -- register_copy 
  // [176] phi count_neighbors::j#2 = count_neighbors::j#1 [phi:count_neighbors::@6->count_neighbors::@2#1] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // apply_rules
// void apply_rules()
apply_rules: {

    // constants

    // variables

  .label apply_rules__10 = $3e
  .label apply_rules__11 = $40
  .label i = $14
  .label live_neighbors = $e
    // [104] phi from apply_rules to apply_rules::@1 [phi:apply_rules->apply_rules::@1]
  // [104] phi apply_rules::i#2 = 0 [phi:apply_rules->apply_rules::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // apply_rules::@1
__b1:
  // [105] if(apply_rules::i#2<(unsigned int)$20*$18) goto apply_rules::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$20*$18
  bcc __b2
  bne !+
  lda.z i
  cmp #<$20*$18
  bcc __b2
!:
  // apply_rules::@return
  // [106] return 
  rts
  // apply_rules::@2
__b2:
  // [107] count_neighbors::index#0 = apply_rules::i#2
  // [108] call count_neighbors
  jsr count_neighbors
  // [109] count_neighbors::return#2 = count_neighbors::count#10
  // apply_rules::@6
  // [110] apply_rules::live_neighbors#0 = count_neighbors::return#2
  // [111] apply_rules::$10 = grid + apply_rules::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<grid
  sta.z apply_rules__10
  lda.z i+1
  adc #>grid
  sta.z apply_rules__10+1
  // [112] if(*apply_rules::$10==1) goto apply_rules::@3 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #1
  ldy #0
  cmp (apply_rules__10),y
  beq __b3
  // apply_rules::@8
  // [113] if(*apply_rules::$10==2) goto apply_rules::@3 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #2
  cmp (apply_rules__10),y
  beq __b3
  // apply_rules::@5
  // [114] apply_rules::$11 = new_grid + apply_rules::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<new_grid
  sta.z apply_rules__11
  lda.z i+1
  adc #>new_grid
  sta.z apply_rules__11+1
  // [115] *apply_rules::$11 = 0 -- _deref_pbuz1=vbuc1 
  tya
  tay
  sta (apply_rules__11),y
  // [116] reproduction::grid = grid -- pbuz1=pbuc1 
  lda #<grid
  sta.z bacteria_reproduction.reproduction.grid
  lda #>grid
  sta.z bacteria_reproduction.reproduction.grid+1
  // [117] reproduction::new_grid = new_grid -- pbuz1=pbuc1 
  lda #<new_grid
  sta.z bacteria_reproduction.reproduction.new_grid
  lda #>new_grid
  sta.z bacteria_reproduction.reproduction.new_grid+1
  // [118] reproduction::index = apply_rules::i#2 -- vwuz1=vwuz2 
  lda.z i
  sta.z bacteria_reproduction.reproduction.index
  lda.z i+1
  sta.z bacteria_reproduction.reproduction.index+1
  // [119] reproduction::live_neighbors = apply_rules::live_neighbors#0 -- vwuz1=vwuz2 
  lda.z live_neighbors
  sta.z bacteria_reproduction.reproduction.live_neighbors
  lda.z live_neighbors+1
  sta.z bacteria_reproduction.reproduction.live_neighbors+1
  // [120] callexecute reproduction  -- call_var_near 
  jsr bacteria_reproduction.reproduction
  // apply_rules::@4
__b4:
  // [121] apply_rules::i#1 = ++ apply_rules::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [104] phi from apply_rules::@4 to apply_rules::@1 [phi:apply_rules::@4->apply_rules::@1]
  // [104] phi apply_rules::i#2 = apply_rules::i#1 [phi:apply_rules::@4->apply_rules::@1#0] -- register_copy 
  jmp __b1
  // apply_rules::@3
__b3:
  // [122] basic_survival::grid = grid -- pbuz1=pbuc1 
  lda #<grid
  sta.z bacteria_survival.basic_survival.grid
  lda #>grid
  sta.z bacteria_survival.basic_survival.grid+1
  // [123] basic_survival::new_grid = new_grid -- pbuz1=pbuc1 
  lda #<new_grid
  sta.z bacteria_survival.basic_survival.new_grid
  lda #>new_grid
  sta.z bacteria_survival.basic_survival.new_grid+1
  // [124] basic_survival::index = apply_rules::i#2 -- vwuz1=vwuz2 
  lda.z i
  sta.z bacteria_survival.basic_survival.index
  lda.z i+1
  sta.z bacteria_survival.basic_survival.index+1
  // [125] basic_survival::live_neighbors = apply_rules::live_neighbors#0 -- vwuz1=vwuz2 
  lda.z live_neighbors
  sta.z bacteria_survival.basic_survival.live_neighbors
  lda.z live_neighbors+1
  sta.z bacteria_survival.basic_survival.live_neighbors+1
  // [126] callexecute basic_survival  -- call_var_near 
  jsr bacteria_survival.basic_survival
  // [127] call environmental_influence
  // [197] phi from apply_rules::@3 to environmental_influence [phi:apply_rules::@3->environmental_influence]
  jsr bacteria_environmental.environmental_influence
  // apply_rules::@7
  // [128] mutation::new_grid = new_grid -- pbuz1=pbuc1 
  lda #<new_grid
  sta.z bacteria_mutation.mutation.new_grid
  lda #>new_grid
  sta.z bacteria_mutation.mutation.new_grid+1
  // [129] mutation::index = apply_rules::i#2 -- vwuz1=vwuz2 
  lda.z i
  sta.z bacteria_mutation.mutation.index
  lda.z i+1
  sta.z bacteria_mutation.mutation.index+1
  // [130] callexecute mutation  -- call_var_near 
  jsr bacteria_mutation.mutation
  jmp __b4
}

    // code segment
.segment Code
  // update_grid
// void update_grid()
update_grid: {

    // constants

    // variables

  .label i = $e
  .label update_grid__1 = $18
  .label update_grid__2 = $14
    // [132] phi from update_grid to update_grid::@1 [phi:update_grid->update_grid::@1]
  // [132] phi update_grid::i#2 = 0 [phi:update_grid->update_grid::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // update_grid::@1
__b1:
  // [133] if(update_grid::i#2<(unsigned int)$20*$18) goto update_grid::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$20*$18
  bcc __b2
  bne !+
  lda.z i
  cmp #<$20*$18
  bcc __b2
!:
  // update_grid::@return
  // [134] return 
  rts
  // update_grid::@2
__b2:
  // [135] update_grid::$1 = new_grid + update_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<new_grid
  sta.z update_grid__1
  lda.z i+1
  adc #>new_grid
  sta.z update_grid__1+1
  // [136] update_grid::$2 = grid + update_grid::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<grid
  sta.z update_grid__2
  lda.z i+1
  adc #>grid
  sta.z update_grid__2+1
  // [137] *update_grid::$2 = *update_grid::$1 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (update_grid__1),y
  sta (update_grid__2),y
  // [138] update_grid::i#1 = ++ update_grid::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [132] phi from update_grid::@2 to update_grid::@1 [phi:update_grid::@2->update_grid::@1]
  // [132] phi update_grid::i#2 = update_grid::i#1 [phi:update_grid::@2->update_grid::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // render_screen
// void render_screen()
render_screen: {

    // constants

    // variables

  .label grid_index = $12
  .label i = 4
  .label i1 = $e
  .label render_screen__10 = $42
  .label render_screen__11 = $44
  .label render_screen__12 = $14
  .label render_screen__13 = $18
  .label render_screen__6 = $40
  .label render_screen__7 = $1a
  .label render_screen__8 = $3e
  .label render_screen__9 = $10
  .label screen_index = $16
  .label y = $46
    // [140] phi from render_screen to render_screen::@1 [phi:render_screen->render_screen::@1]
  // [140] phi render_screen::i#2 = 0 [phi:render_screen->render_screen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
// Clear the screen buffer
  // render_screen::@1
__b1:
  // [141] if(render_screen::i#2<(unsigned int)$28*$18) goto render_screen::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$28*$18
  bcs !__b2+
  jmp __b2
!__b2:
  bne !+
  lda.z i
  cmp #<$28*$18
  bcs !__b2+
  jmp __b2
!__b2:
!:
  // [142] phi from render_screen::@1 to render_screen::@3 [phi:render_screen::@1->render_screen::@3]
  // [142] phi render_screen::screen_index#11 = 0 [phi:render_screen::@1->render_screen::@3#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z screen_index
  sta.z screen_index+1
  // [142] phi render_screen::grid_index#10 = 0 [phi:render_screen::@1->render_screen::@3#1] -- vwuz1=vwuc1 
  sta.z grid_index
  sta.z grid_index+1
  // [142] phi render_screen::y#2 = 0 [phi:render_screen::@1->render_screen::@3#2] -- vbuz1=vbuc1 
  sta.z y
  // render_screen::@3
__b3:
  // [143] if(render_screen::y#2<$18) goto render_screen::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$18
  bcc __b6
  // [144] phi from render_screen::@3 to render_screen::@12 [phi:render_screen::@3->render_screen::@12]
  // [144] phi render_screen::i1#2 = 0 [phi:render_screen::@3->render_screen::@12#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i1
  sta.z i1+1
// Copy the screen buffer to the simulated memory starting at 0x8000
  // render_screen::@12
__b12:
  // [145] if(render_screen::i1#2<(unsigned int)$28*$18) goto render_screen::@13 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i1+1
  cmp #>$28*$18
  bcc __b13
  bne !+
  lda.z i1
  cmp #<$28*$18
  bcc __b13
!:
  // render_screen::@return
  // [146] return 
  rts
  // render_screen::@13
__b13:
  // [147] render_screen::$12 = screen + render_screen::i1#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i1
  clc
  adc #<screen
  sta.z render_screen__12
  lda.z i1+1
  adc #>screen
  sta.z render_screen__12+1
  // [148] render_screen::$13 = memory + render_screen::i1#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i1
  clc
  adc #<memory
  sta.z render_screen__13
  lda.z i1+1
  adc #>memory
  sta.z render_screen__13+1
  // [149] *render_screen::$13 = *render_screen::$12 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (render_screen__12),y
  sta (render_screen__13),y
  // [150] render_screen::i1#1 = ++ render_screen::i1#2 -- vwuz1=_inc_vwuz1 
  inc.z i1
  bne !+
  inc.z i1+1
!:
  // [144] phi from render_screen::@13 to render_screen::@12 [phi:render_screen::@13->render_screen::@12]
  // [144] phi render_screen::i1#2 = render_screen::i1#1 [phi:render_screen::@13->render_screen::@12#0] -- register_copy 
  jmp __b12
  // [151] phi from render_screen::@3 to render_screen::@4 [phi:render_screen::@3->render_screen::@4]
__b6:
  // [151] phi render_screen::screen_index#10 = render_screen::screen_index#11 [phi:render_screen::@3->render_screen::@4#0] -- register_copy 
  // [151] phi render_screen::grid_index#11 = render_screen::grid_index#10 [phi:render_screen::@3->render_screen::@4#1] -- register_copy 
  // [151] phi render_screen::x#2 = 0 [phi:render_screen::@3->render_screen::@4#2] -- vbuxx=vbuc1 
  ldx #0
  // render_screen::@4
__b4:
  // [152] if(render_screen::x#2<$20) goto render_screen::@5 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$20
  bcc __b5
  // render_screen::@6
  // [153] render_screen::screen_index#1 = render_screen::screen_index#10 + $28-$20 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$28-$20
  clc
  adc.z screen_index
  sta.z screen_index
  bcc !+
  inc.z screen_index+1
!:
  // [154] render_screen::y#1 = ++ render_screen::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [142] phi from render_screen::@6 to render_screen::@3 [phi:render_screen::@6->render_screen::@3]
  // [142] phi render_screen::screen_index#11 = render_screen::screen_index#1 [phi:render_screen::@6->render_screen::@3#0] -- register_copy 
  // [142] phi render_screen::grid_index#10 = render_screen::grid_index#11 [phi:render_screen::@6->render_screen::@3#1] -- register_copy 
  // [142] phi render_screen::y#2 = render_screen::y#1 [phi:render_screen::@6->render_screen::@3#2] -- register_copy 
  jmp __b3
  // render_screen::@5
__b5:
  // [155] render_screen::$7 = grid + render_screen::grid_index#11 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z grid_index
  clc
  adc #<grid
  sta.z render_screen__7
  lda.z grid_index+1
  adc #>grid
  sta.z render_screen__7+1
  // [156] if(*render_screen::$7==1) goto render_screen::@7 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #1
  ldy #0
  cmp (render_screen__7),y
  beq __b7
  // render_screen::@10
  // [157] render_screen::$9 = grid + render_screen::grid_index#11 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z grid_index
  clc
  adc #<grid
  sta.z render_screen__9
  lda.z grid_index+1
  adc #>grid
  sta.z render_screen__9+1
  // [158] if(*render_screen::$9==2) goto render_screen::@8 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #2
  cmp (render_screen__9),y
  beq __b8
  // render_screen::@11
  // [159] render_screen::$11 = screen + render_screen::screen_index#10 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z screen_index
  clc
  adc #<screen
  sta.z render_screen__11
  lda.z screen_index+1
  adc #>screen
  sta.z render_screen__11+1
  // [160] *render_screen::$11 = '.' -- _deref_pbuz1=vbuc1 
  lda #'.'
  sta (render_screen__11),y
  // render_screen::@9
__b9:
  // [161] render_screen::grid_index#1 = ++ render_screen::grid_index#11 -- vwuz1=_inc_vwuz1 
  inc.z grid_index
  bne !+
  inc.z grid_index+1
!:
  // [162] render_screen::screen_index#2 = ++ render_screen::screen_index#10 -- vwuz1=_inc_vwuz1 
  inc.z screen_index
  bne !+
  inc.z screen_index+1
!:
  // [163] render_screen::x#1 = ++ render_screen::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [151] phi from render_screen::@9 to render_screen::@4 [phi:render_screen::@9->render_screen::@4]
  // [151] phi render_screen::screen_index#10 = render_screen::screen_index#2 [phi:render_screen::@9->render_screen::@4#0] -- register_copy 
  // [151] phi render_screen::grid_index#11 = render_screen::grid_index#1 [phi:render_screen::@9->render_screen::@4#1] -- register_copy 
  // [151] phi render_screen::x#2 = render_screen::x#1 [phi:render_screen::@9->render_screen::@4#2] -- register_copy 
  jmp __b4
  // render_screen::@8
__b8:
  // [164] render_screen::$10 = screen + render_screen::screen_index#10 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z screen_index
  clc
  adc #<screen
  sta.z render_screen__10
  lda.z screen_index+1
  adc #>screen
  sta.z render_screen__10+1
  // [165] *render_screen::$10 = 'x' -- _deref_pbuz1=vbuc1 
  lda #'x'
  ldy #0
  sta (render_screen__10),y
  jmp __b9
  // render_screen::@7
__b7:
  // [166] render_screen::$8 = screen + render_screen::screen_index#10 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z screen_index
  clc
  adc #<screen
  sta.z render_screen__8
  lda.z screen_index+1
  adc #>screen
  sta.z render_screen__8+1
  // [167] *render_screen::$8 = 'o' -- _deref_pbuz1=vbuc1 
  lda #'o'
  ldy #0
  sta (render_screen__8),y
  jmp __b9
  // render_screen::@2
__b2:
  // [168] render_screen::$6 = screen + render_screen::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<screen
  sta.z render_screen__6
  lda.z i+1
  adc #>screen
  sta.z render_screen__6+1
  // [169] *render_screen::$6 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (render_screen__6),y
  // [170] render_screen::i#1 = ++ render_screen::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [140] phi from render_screen::@2 to render_screen::@1 [phi:render_screen::@2->render_screen::@1]
  // [140] phi render_screen::i#2 = render_screen::i#1 [phi:render_screen::@2->render_screen::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main_loop
// void main_loop()
main_loop: {

    // constants

    // variables

  .label i = $47
    // [93] phi from main_loop to main_loop::@1 [phi:main_loop->main_loop::@1]
  // [93] phi main_loop::i#2 = 0 [phi:main_loop->main_loop::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main_loop::@1
__b1:
  // [94] if(main_loop::i#2<$64) goto main_loop::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #$64
  bcc __b2
!:
  // main_loop::@return
  // [95] return 
  rts
  // [96] phi from main_loop::@1 to main_loop::@2 [phi:main_loop::@1->main_loop::@2]
  // main_loop::@2
__b2:
  // [97] call apply_rules
// Run for 100 iterations
  // [103] phi from main_loop::@2 to apply_rules [phi:main_loop::@2->apply_rules]
  jsr apply_rules
  // [98] phi from main_loop::@2 to main_loop::@3 [phi:main_loop::@2->main_loop::@3]
  // main_loop::@3
  // [99] call update_grid
  // [131] phi from main_loop::@3 to update_grid [phi:main_loop::@3->update_grid]
  jsr update_grid
  // [100] phi from main_loop::@3 to main_loop::@4 [phi:main_loop::@3->main_loop::@4]
  // main_loop::@4
  // [101] call render_screen
  // [139] phi from main_loop::@4 to render_screen [phi:main_loop::@4->render_screen]
  jsr render_screen
  // main_loop::@5
  // [102] main_loop::i#1 = ++ main_loop::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [93] phi from main_loop::@5 to main_loop::@1 [phi:main_loop::@5->main_loop::@1]
  // [93] phi main_loop::i#2 = main_loop::i#1 [phi:main_loop::@5->main_loop::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

    // [34] call initialize_grid
  // [40] phi from main to initialize_grid [phi:main->initialize_grid]
  jsr initialize_grid
  // [35] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [36] call debug_print_grid
  // [57] phi from main::@1 to debug_print_grid [phi:main::@1->debug_print_grid]
  jsr debug_print_grid
  // [37] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [38] call main_loop
// Print initial grid state for debugging
  // [92] phi from main::@2 to main_loop [phi:main::@2->main_loop]
  jsr main_loop
  // main::@return
  // [39] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call __bacteria_survival_start
  // [23] phi from __start::@1 to __bacteria_survival_start [phi:__start::@1->__bacteria_survival_start]
  jsr bacteria_survival.__bacteria_survival_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call __bacteria_environmental_start
  // [25] phi from __start::@2 to __bacteria_environmental_start [phi:__start::@2->__bacteria_environmental_start]
  jsr bacteria_environmental.__bacteria_environmental_start
  // [6] phi from __start::@2 to __start::@3 [phi:__start::@2->__start::@3]
  // __start::@3
  // [7] call __bacteria_mutation_start
  // [27] phi from __start::@3 to __bacteria_mutation_start [phi:__start::@3->__bacteria_mutation_start]
  jsr bacteria_mutation.__bacteria_mutation_start
  // [8] phi from __start::@3 to __start::@4 [phi:__start::@3->__start::@4]
  // __start::@4
  // [9] call __bacteria_reproduction_start
  // [29] phi from __start::@4 to __bacteria_reproduction_start [phi:__start::@4->__bacteria_reproduction_start]
  jsr bacteria_reproduction.__bacteria_reproduction_start
  // [10] phi from __start::@4 to __start::@5 [phi:__start::@4->__start::@5]
  // __start::@5
  // [11] call __bacteria_rand_start
  // [31] phi from __start::@5 to __bacteria_rand_start [phi:__start::@5->__bacteria_rand_start]
  jsr bacteria_rand.__bacteria_rand_start
  // [12] phi from __start::@5 to __start::@6 [phi:__start::@5->__start::@6]
  // __start::@6
  // [13] call main
  // [33] phi from __start::@6 to main [phi:__start::@6->main]
  jsr main
  // __start::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  grid: .fill $20*$18, 0
.segment Data
  new_grid: .fill $20*$18, 0
.segment Data
  screen: .fill $28*$18, 0

.namespace bacteria_environmental {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // environmental_influence
// void bacteria_environmental.environmental_influence(__zp(4) char *new_grid, __zp(6) unsigned int index)
environmental_influence: {

    // constants

    // variables

  .label environmental_influence__0 = $1c
  .label environmental_influence__4 = $1e
  .label index = $20
  .label index_1 = $22
  .label new_grid = $24
  .label new_grid_1 = $1e
    // [4] callexecute rand  -- call_var_near 
  jsr bacteria_rand.rand
  // [5] environmental_influence::$0 = rand::return -- vwuz1=vwuz2 
  lda.z bacteria_rand.rand.return
  sta.z environmental_influence__0
  lda.z bacteria_rand.rand.return+1
  sta.z environmental_influence__0+1
  // [6] environmental_influence::$1 = environmental_influence::$0 & 3 -- vbuaa=vwuz1_band_vbuc1 
  lda #3
  and.z environmental_influence__0
  // [7] if(environmental_influence::$1!=0) goto environmental_influence::@return -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __breturn
  // environmental_influence::@1
  // [8] environmental_influence::$4 = environmental_influence::new_grid#0 + environmental_influence::index#0 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z environmental_influence__4
  adc.z index_1
  sta.z environmental_influence__4
  lda.z environmental_influence__4+1
  adc.z index_1+1
  sta.z environmental_influence__4+1
  // [9] *environmental_influence::$4 = 0 -- _deref_pbuz1=vbuc1 
  // 1/4 chance, increasing environmental death probability
  lda #0
  tay
  sta (environmental_influence__4),y
  // environmental_influence::@return
__breturn:
  // [10] return 
  rts
}

    // code segment
.segment Code
  // __bacteria_environmental_start
// void bacteria_environmental.__bacteria_environmental_start()
__bacteria_environmental_start: {

    // constants

    // variables

    // [1] phi from __bacteria_environmental_start to __bacteria_environmental_start::__init1 [phi:__bacteria_environmental_start->__bacteria_environmental_start::__init1]
  // __bacteria_environmental_start::__init1
  // __bacteria_environmental_start::@return
  // [2] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace bacteria_mutation {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // mutation
// void bacteria_mutation.mutation(__zp(6) char *new_grid, __zp(8) unsigned int index)
mutation: {

    // constants

    // variables

  .label index = $26
  .label mutation__0 = $28
  .label mutation__4 = $2a
  .label new_grid = $2a
    // [4] callexecute rand  -- call_var_near 
  jsr bacteria_rand.rand
  // [5] mutation::$0 = rand::return -- vwuz1=vwuz2 
  lda.z bacteria_rand.rand.return
  sta.z mutation__0
  lda.z bacteria_rand.rand.return+1
  sta.z mutation__0+1
  // [6] mutation::$1 = mutation::$0 & 7 -- vbuaa=vwuz1_band_vbuc1 
  lda #7
  and.z mutation__0
  // [7] if(mutation::$1!=0) goto mutation::@return -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __breturn
  // mutation::@1
  // [8] mutation::$4 = mutation::new_grid + mutation::index -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z mutation__4
  adc.z index
  sta.z mutation__4
  lda.z mutation__4+1
  adc.z index+1
  sta.z mutation__4+1
  // [9] *mutation::$4 = 2 -- _deref_pbuz1=vbuc1 
  // 1/8 chance for higher mutation rate
  lda #2
  ldy #0
  sta (mutation__4),y
  // mutation::@return
__breturn:
  // [10] return 
  rts
}

    // code segment
.segment Code
  // __bacteria_mutation_start
// void bacteria_mutation.__bacteria_mutation_start()
__bacteria_mutation_start: {

    // constants

    // variables

    // [1] phi from __bacteria_mutation_start to __bacteria_mutation_start::__init1 [phi:__bacteria_mutation_start->__bacteria_mutation_start::__init1]
  // __bacteria_mutation_start::__init1
  // __bacteria_mutation_start::@return
  // [2] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace bacteria_reproduction {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // reproduction
// void bacteria_reproduction.reproduction(__zp(6) char *grid, __zp(4) char *new_grid, __zp(8) unsigned int index, __zp($a) unsigned int live_neighbors)
reproduction: {

    // constants

    // variables

  .label grid = $2c
  .label index = $2e
  .label live_neighbors = $30
  .label new_grid = $32
  .label reproduction__4 = $34
  .label reproduction__5 = $32
    // [2] reproduction::$4 = reproduction::grid + reproduction::index -- pbuz1=pbuz2_plus_vwuz3 
  lda.z grid
  clc
  adc.z index
  sta.z reproduction__4
  lda.z grid+1
  adc.z index+1
  sta.z reproduction__4+1
  // [3] if(*reproduction::$4!=0) goto reproduction::@return -- _deref_pbuz1_neq_0_then_la1 
  ldy #0
  lda (reproduction__4),y
  cmp #0
  bne __breturn
  // reproduction::@2
  // [4] if(reproduction::live_neighbors!=3) goto reproduction::@return -- vwuz1_neq_vbuc1_then_la1 
  lda.z live_neighbors+1
  bne __breturn
  lda.z live_neighbors
  cmp #3
  bne __breturn
  // reproduction::@1
  // [5] reproduction::$5 = reproduction::new_grid + reproduction::index -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z reproduction__5
  adc.z index
  sta.z reproduction__5
  lda.z reproduction__5+1
  adc.z index+1
  sta.z reproduction__5+1
  // [6] *reproduction::$5 = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (reproduction__5),y
  // reproduction::@return
__breturn:
  // [7] return 
  rts
}

    // code segment
.segment Code
  // __bacteria_reproduction_start
// void bacteria_reproduction.__bacteria_reproduction_start()
__bacteria_reproduction_start: {

    // constants

    // variables

    // __bacteria_reproduction_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace bacteria_rand {
    // File Comments
  // Global constants and variables

    // constants

    // variables

  .label seed = 2
    // code segment
.segment Code
  // rand
// Simple Xorshift pseudo-random number generator
// __zp(2) unsigned int bacteria_rand.rand()
rand: {

    // constants

    // variables

  .label rand__0 = 6
  .label rand__1 = 8
  .label rand__2 = $a
  .label return = $c
    // [3] rand::$0 = seed << $d -- vwuz1=vwuz2_rol_vbuc1 
  ldy #$d
  lda.z seed
  sta.z rand__0
  lda.z seed+1
  sta.z rand__0+1
  cpy #0
  beq !e+
!:
  asl.z rand__0
  rol.z rand__0+1
  dey
  bne !-
!e:
  // [4] seed = seed ^ rand::$0 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z seed
  eor.z rand__0
  sta.z seed
  lda.z seed+1
  eor.z rand__0+1
  sta.z seed+1
  // [5] rand::$1 = seed >> $11 -- vwuz1=vwuz2_ror_vbuc1 
  ldy #$11
  lda.z seed
  sta.z rand__1
  lda.z seed+1
  sta.z rand__1+1
  cpy #0
  beq !e+
!:
  lsr.z rand__1+1
  ror.z rand__1
  dey
  bne !-
!e:
  // [6] seed = seed ^ rand::$1 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z seed
  eor.z rand__1
  sta.z seed
  lda.z seed+1
  eor.z rand__1+1
  sta.z seed+1
  // [7] rand::$2 = seed << 5 -- vwuz1=vwuz2_rol_5 
  lda.z seed
  asl
  sta.z rand__2
  lda.z seed+1
  rol
  sta.z rand__2+1
  asl.z rand__2
  rol.z rand__2+1
  asl.z rand__2
  rol.z rand__2+1
  asl.z rand__2
  rol.z rand__2+1
  asl.z rand__2
  rol.z rand__2+1
  // [8] seed = seed ^ rand::$2 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z seed
  eor.z rand__2
  sta.z seed
  lda.z seed+1
  eor.z rand__2+1
  sta.z seed+1
  // [9] seed = ++ seed -- vwuz1=_inc_vwuz1 
  inc.z seed
  bne !+
  inc.z seed+1
!:
  // [10] rand::$3 = byte0  seed -- vbuaa=_byte0_vwuz1 
  lda.z seed
  // [11] *((char *) 1024+$26) = rand::$3 -- _deref_pbuc1=vbuaa 
  sta $400+$26
  // [12] rand::$4 = byte1  seed -- vbuaa=_byte1_vwuz1 
  lda.z seed+1
  // [13] *((char *) 1024+$27) = rand::$4 -- _deref_pbuc1=vbuaa 
  sta $400+$27
  // [14] rand::return = seed -- vwuz1=vwuz2 
  lda.z seed
  sta.z return
  lda.z seed+1
  sta.z return+1
  // rand::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // __bacteria_rand_start
// void bacteria_rand.__bacteria_rand_start()
__bacteria_rand_start: {

    // constants

    // variables

    // __bacteria_rand_start::__init1
  // [1] seed = 0 -- vwuz1=vwuc1 
  lda #<0
  sta.z seed
  sta.z seed+1
  // __bacteria_rand_start::@return
  // [2] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace bacteria_survival {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // basic_survival
// void bacteria_survival.basic_survival(__zp(2) char *grid, __zp(4) char *new_grid, __zp(6) unsigned int index, __zp(8) unsigned int live_neighbors)
basic_survival: {

    // constants

    // variables

  .label basic_survival__3 = $36
  .label basic_survival__4 = $38
  .label basic_survival__5 = $3a
  .label grid = $38
  .label index = $36
  .label live_neighbors = $3c
  .label new_grid = $3a
    // [2] if(basic_survival::live_neighbors<2) goto basic_survival::@1 -- vwuz1_lt_vbuc1_then_la1 
  lda.z live_neighbors+1
  bne !+
  lda.z live_neighbors
  cmp #2
  bcc __b1
!:
  // basic_survival::@3
  // [3] if(basic_survival::live_neighbors>=3+1) goto basic_survival::@1 -- vwuz1_ge_vbuc1_then_la1 
  lda.z live_neighbors+1
  bne __b1
  lda.z live_neighbors
  cmp #3+1
  bcs __b1
!:
  // basic_survival::@2
  // [4] basic_survival::$4 = basic_survival::grid + basic_survival::index -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z basic_survival__4
  adc.z index
  sta.z basic_survival__4
  lda.z basic_survival__4+1
  adc.z index+1
  sta.z basic_survival__4+1
  // [5] basic_survival::$5 = basic_survival::new_grid + basic_survival::index -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z basic_survival__5
  adc.z index
  sta.z basic_survival__5
  lda.z basic_survival__5+1
  adc.z index+1
  sta.z basic_survival__5+1
  // [6] *basic_survival::$5 = *basic_survival::$4 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (basic_survival__4),y
  sta (basic_survival__5),y
  // basic_survival::@return
  // [7] return 
  rts
  // basic_survival::@1
__b1:
  // [8] basic_survival::$3 = basic_survival::new_grid + basic_survival::index -- pbuz1=pbuz2_plus_vwuz1 
  clc
  lda.z basic_survival__3
  adc.z new_grid
  sta.z basic_survival__3
  lda.z basic_survival__3+1
  adc.z new_grid+1
  sta.z basic_survival__3+1
  // [9] *basic_survival::$3 = 0 -- _deref_pbuz1=vbuc1 
  // Standard Conway's Game of Life rules
  lda #0
  tay
  sta (basic_survival__3),y
  rts
}

    // code segment
.segment Code
  // __bacteria_survival_start
// void bacteria_survival.__bacteria_survival_start()
__bacteria_survival_start: {

    // constants

    // variables

    // __bacteria_survival_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
