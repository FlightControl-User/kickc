  
   .segmentdef Code
   .segmentdef Data

.namespace calc_lib {
    // File Comments
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // plus
// __register(A) char calc_lib.plus(__zp($17) char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $18
  .label a_1 = $17
  .label b = $19
    // [8] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [9] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [10] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a_1
  // [11] multiply::d#0 = plus::r#0
  // [12] call multiply
  // [17] phi from plus to multiply [phi:plus->multiply]
  // [17] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [13] multiply::return#0 = multiply::return#2
  // plus::@1
  // [14] plus::return#0 = multiply::return#0
  // plus::@return
  // [15] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [16] return 
  rts
}

    // code segment
.segment Code
  // min
// __register(A) char calc_lib.min(__zp($17) char a, __register(A) char b)
min: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $18
  .label a_1 = $17
  .label b = $19
    // [0] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [1] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [2] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbuz1_minus_vbuaa 
  eor #$ff
  sec
  adc.z a_1
  // [3] call multiply
  // [17] phi from min to multiply [phi:min->multiply]
  // [17] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [4] multiply::return#1 = multiply::return#2
  // min::@1
  // [5] min::return#0 = multiply::return#1
  // min::@return
  // [6] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [7] return 
  rts
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [18] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [19] return 
  rts
}

    // Exported Global Data

} // namespace
