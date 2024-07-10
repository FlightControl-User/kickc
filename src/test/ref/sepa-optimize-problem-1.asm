  // Commodore 64 PRG executable file
.file [name="sepa-optimize-problem-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Parameter "c" to _copyDigitToAnySprite is passed incorrectly to an unused c_1 in the first call in  _updateLupineSprite
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label SPR_POTATO_UI = $a00
  .label SPR_LUPINE_UI = $a40

    // variables

  .label SCREEN = 2
    // code segment
.segment Code
  // xputc
// void xputc(__register(A) char c)
xputc: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [5] xputc::c#0 = stackidx(char,xputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [6] *SCREEN = xputc::c#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (SCREEN),y
  // [7] SCREEN = ++ SCREEN -- pbuz1=_inc_pbuz1 
  inc.z SCREEN
  bne !+
  inc.z SCREEN+1
!:
  // xputc::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // _updatePotatoSprite
// void _updatePotatoSprite()
_updatePotatoSprite: {

    // constants

    // variables

    // [14] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [15] callexecute xputc  -- call_vprc1 
  jsr xputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [17] _copyDigitToAnySprite::c#0 = *num2str -- vbuyy=_deref_pbuc1 
  ldy num2str
  // [18] call _copyDigitToAnySprite
  // [28] phi from _updatePotatoSprite to _copyDigitToAnySprite [phi:_updatePotatoSprite->_copyDigitToAnySprite]
  // [28] phi _copyDigitToAnySprite::pointer#3 = SPR_POTATO_UI [phi:_updatePotatoSprite->_copyDigitToAnySprite#0] -- pbuz1=pbuc1 
  lda #<SPR_POTATO_UI
  sta.z _copyDigitToAnySprite.pointer
  lda #>SPR_POTATO_UI
  sta.z _copyDigitToAnySprite.pointer+1
  // [28] phi _copyDigitToAnySprite::c#3 = _copyDigitToAnySprite::c#0 [phi:_updatePotatoSprite->_copyDigitToAnySprite#1] -- register_copy 
  jsr _copyDigitToAnySprite
  // _updatePotatoSprite::@return
  // [19] return 
  rts
}

    // code segment
.segment Code
  // _updateLupineSprite
// void _updateLupineSprite()
_updateLupineSprite: {

    // constants

    // variables

    // [20] stackpush(char) = 1 -- _stackpushbyte_=vbuc1 
  lda #1
  pha
  // [21] callexecute xputc  -- call_vprc1 
  jsr xputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [23] _copyDigitToAnySprite::c#1 = *num2str -- vbuyy=_deref_pbuc1 
  ldy num2str
  // [24] call _copyDigitToAnySprite
  // [28] phi from _updateLupineSprite to _copyDigitToAnySprite [phi:_updateLupineSprite->_copyDigitToAnySprite]
  // [28] phi _copyDigitToAnySprite::pointer#3 = SPR_LUPINE_UI [phi:_updateLupineSprite->_copyDigitToAnySprite#0] -- pbuz1=pbuc1 
  lda #<SPR_LUPINE_UI
  sta.z _copyDigitToAnySprite.pointer
  lda #>SPR_LUPINE_UI
  sta.z _copyDigitToAnySprite.pointer+1
  // [28] phi _copyDigitToAnySprite::c#3 = _copyDigitToAnySprite::c#1 [phi:_updateLupineSprite->_copyDigitToAnySprite#1] -- register_copy 
  jsr _copyDigitToAnySprite
  // _updateLupineSprite::@1
  // [25] _copyDigitToAnySprite::c#2 = *(num2str+1) -- vbuyy=_deref_pbuc1 
  ldy num2str+1
  // [26] call _copyDigitToAnySprite
  // [28] phi from _updateLupineSprite::@1 to _copyDigitToAnySprite [phi:_updateLupineSprite::@1->_copyDigitToAnySprite]
  // [28] phi _copyDigitToAnySprite::pointer#3 = SPR_LUPINE_UI [phi:_updateLupineSprite::@1->_copyDigitToAnySprite#0] -- pbuz1=pbuc1 
  lda #<SPR_LUPINE_UI
  sta.z _copyDigitToAnySprite.pointer
  lda #>SPR_LUPINE_UI
  sta.z _copyDigitToAnySprite.pointer+1
  // [28] phi _copyDigitToAnySprite::c#3 = _copyDigitToAnySprite::c#2 [phi:_updateLupineSprite::@1->_copyDigitToAnySprite#1] -- register_copy 
  jsr _copyDigitToAnySprite
  // _updateLupineSprite::@return
  // [27] return 
  rts
}

    // code segment
.segment Code
  // _copyDigitToAnySprite
// void _copyDigitToAnySprite(__zp(2) char *pointer, __register(Y) char c)
_copyDigitToAnySprite: {

    // constants

    // variables

  .label pointer = 4
    // [29] if(_copyDigitToAnySprite::c#3==$f0) goto _copyDigitToAnySprite::@1 -- vbuyy_eq_vbuc1_then_la1 
  cpy #$f0
  beq __b1
  // _copyDigitToAnySprite::@2
  // [30] _copyDigitToAnySprite::pointer#3[_copyDigitToAnySprite::c#3] = 1 -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #1
  sta (pointer),y
  // _copyDigitToAnySprite::@return
  // [31] return 
  rts
  // _copyDigitToAnySprite::@1
__b1:
  // [32] _copyDigitToAnySprite::pointer#3[_copyDigitToAnySprite::c#3] = 0 -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #0
  sta (pointer),y
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [10] call _updatePotatoSprite
  jsr _updatePotatoSprite
  // [11] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [12] call _updateLupineSprite
  jsr _updateLupineSprite
  // main::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] SCREEN = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z SCREEN
  lda #>$400
  sta.z SCREEN+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [9] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  num2str: .fill 3, 0

