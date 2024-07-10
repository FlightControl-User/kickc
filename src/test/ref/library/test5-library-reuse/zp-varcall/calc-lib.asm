  
   .segmentdef Code
   .segmentdef Data

.namespace calc_lib {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // plus
// __zp($17) char calc_lib.plus(__zp($18) char a, __zp($19) char b)
plus: {

    // constants

    // variables

  .label a = $18
  .label b = $19
  .label return = $17
    // [6] plus::r#0 = plus::a + plus::b -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a
  clc
  adc.z b
  // [7] multiply::d#0 = plus::r#0
  // [8] call multiply
  // [13] phi from plus to multiply [phi:plus->multiply]
  // [13] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [9] multiply::return#0 = multiply::return#2
  // plus::@1
  // [10] plus::$1 = multiply::return#0
  // [11] plus::return = plus::$1 -- vbuz1=vbuaa 
  sta.z return
  // plus::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // min
// __zp($17) char calc_lib.min(__zp($18) char a, __zp($19) char b)
min: {

    // constants

    // variables

  .label a = $18
  .label b = $19
  .label return = $17
    // [0] multiply::d#1 = min::a - min::b -- vbuaa=vbuz1_minus_vbuz2 
  lda.z a
  sec
  sbc.z b
  // [1] call multiply
  // [13] phi from min to multiply [phi:min->multiply]
  // [13] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [2] multiply::return#1 = multiply::return#2
  // min::@1
  // [3] min::$1 = multiply::return#1
  // [4] min::return = min::$1 -- vbuz1=vbuaa 
  sta.z return
  // min::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [14] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [15] return 
  rts
}

    // Exported Global Data

} // namespace
