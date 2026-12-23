  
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
// __mem() char calc_lib.plus(__mem() char a, __mem() char b)
plus: {

    // constants

    // variables

    // [8] plus::r#0 = plus::a + plus::b -- vbuaa=vbum1_plus_vbum2 
  lda a
  clc
  adc b
  // [9] multiply::d#0 = plus::r#0
  // [10] call multiply
  // [15] phi from plus to multiply [phi:plus->multiply]
  // [15] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [11] multiply::return#0 = multiply::return#2
  // plus::@1
  // [12] plus::$1 = multiply::return#0
  // [13] plus::return = plus::$1 -- vbum1=vbuaa 
  sta return
  // plus::@return
  // [14] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
}

    // code segment
.segment Code
  // min
// __mem() char calc_lib.min(__mem() char a, __mem() char b)
min: {

    // constants

    // variables

    // [2] multiply::d#1 = min::a - min::b -- vbuaa=vbum1_minus_vbum2 
  lda a
  sec
  sbc b
  // [3] call multiply
  // [15] phi from min to multiply [phi:min->multiply]
  // [15] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [4] multiply::return#1 = multiply::return#2
  // min::@1
  // [5] min::$1 = multiply::return#1
  // [6] min::return = min::$1 -- vbum1=vbuaa 
  sta return
  // min::@return
  // [7] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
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
