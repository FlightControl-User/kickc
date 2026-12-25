// CBM-II BASIC lives in bank 15. Install a five-byte switch at the
// bottom of its stack, followed by CLI / RTS for the return from C.
.file [name="%O", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Switch, Bridge, Code, Data"]
.segmentdef Basic [start=$0003, max=$00ff]
.segmentdef Switch [start=$0103, max=$013f]
.segmentdef Bridge [start=$0200, max=$03ff]
.segmentdef Code [start=%P, max=$fff9]
.segmentdef Data [startAfter="Code", max=$fff9]
.segment Basic
.const cbm2Bank = %{__CBM2_BANK__}
.word cbm2End, 10
.byte $97
.text "256,120:"
.byte $97
.text "257,169:"
.byte $97
.text "258,"
.byte $30 + cbm2Bank, $3a
.byte $97
.text "259,133:"
.byte $97
.text "260,0:"
.byte $97
.text "261,88:"
.byte $97
.text "262,96:"
.byte $9e
.text "256"
.byte 0
cbm2End: .word 0
.segment Switch
cbm2Return:
    sta $00
// The SYS switches to the program bank at $0105.
    ldx $01
    stx $07
    sta $01
    jmp cbm2Start
    .fill $010e-*, 0
cbm2Enter:
    sty $00
// The matching instructions are copied into bank 15 at $0110.
// IRQ polling runs in the firmware bank, with its own vectors and stack.
cbm2Trampoline:
    cli
    jsr $ff00
    sei
    ldy #cbm2Bank
    sty $00
cbm2Resume:
    sty $01
    rts
.segment Bridge
// $0200. A selects a KERNAL jump table entry, X supplies A and X.
    pha
    lda #$0f
    sta $01
    ldy #2
    pla
    sta ($02),y
    txa
    ldy #$0f
    jmp cbm2Enter
cbm2Start:
    cld
    lda #<cbm2Trampoline
    sta $02
    lda #>cbm2Trampoline
    sta $03
    lda #$0f
    sta $01
    ldy #cbm2Resume-cbm2Trampoline-1
!copy:
    lda cbm2Trampoline,y
    sta ($02),y
    dey
    bpl !copy-
    lda #cbm2Bank
    sta $01
    jsr %E
    ldx $07
    stx $01
    lda #$0f
    jmp cbm2Return
