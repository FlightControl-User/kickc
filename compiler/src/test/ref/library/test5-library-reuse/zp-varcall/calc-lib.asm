  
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
    // [8] plus::r#0 = plus::a + plus::b -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a
  clc
  adc.z b
  // [9] multiply::d#0 = plus::r#0
  // [10] call multiply
  // [15] phi from plus to multiply [phi:plus->multiply]
  // [15] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [11] multiply::return#0 = multiply::return#2
  // plus::@1
  // [12] plus::$1 = multiply::return#0
  // [13] plus::return = plus::$1 -- vbuz1=vbuaa 
  sta.z return
  // plus::@return
  // [14] return 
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
    // [2] multiply::d#1 = min::a - min::b -- vbuaa=vbuz1_minus_vbuz2 
  lda.z a
  sec
  sbc.z b
  // [3] call multiply
  // [15] phi from min to multiply [phi:min->multiply]
  // [15] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [4] multiply::return#1 = multiply::return#2
  // min::@1
  // [5] min::$1 = multiply::return#1
  // [6] min::return = min::$1 -- vbuz1=vbuaa 
  sta.z return
  // min::@return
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

    // [16] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // __calc_lib_start
// void calc_lib.__calc_lib_start()
__calc_lib_start: {

    // constants

    // variables

    // __calc_lib_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
