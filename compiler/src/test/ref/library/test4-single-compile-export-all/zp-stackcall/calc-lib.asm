  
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
// __register(A) char calc_lib.plus(__register(A) char a, __zp($17) char b)
plus: {

    // constants

    // variables

  .label a = $18
  .label b = $19
  .label b_1 = $17
    // [12] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z b_1
  // [13] multiply::d#0 = plus::r#0
  // [14] call multiply
  // [2] phi from plus to multiply [phi:plus->multiply]
  // [2] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr calc_lib.multiply
  // [15] multiply::return#0 = multiply::return#2
  // plus::@1
  // [16] plus::return#0 = multiply::return#0
  // plus::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // min
// __register(A) char calc_lib.min(__register(A) char a, __zp($17) char b)
min: {

    // constants

    // variables

  .label a = $18
  .label b = $19
  .label b_1 = $17
    // [6] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbuaa_minus_vbuz1 
  sec
  sbc.z b_1
  // [7] call multiply
  // [2] phi from min to multiply [phi:min->multiply]
  // [2] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr calc_lib.multiply
  // [8] multiply::return#1 = multiply::return#2
  // min::@1
  // [9] min::return#0 = multiply::return#1
  // min::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // multiply
// __register(A) char calc_lib.multiply(__register(A) char d)
multiply: {

    // constants

    // variables

  .label d = $1a
    // [3] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [4] return 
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
