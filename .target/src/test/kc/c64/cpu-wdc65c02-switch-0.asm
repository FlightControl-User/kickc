// Tests simple switch()-statement
// Expected output 'd1444d'
.cpu _65c02
  // Commodore 64 PRG executable file
.file [name="cpu-wdc65c02-switch-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
.segment Code
main: {
    .label SCREEN = $400
    .label i = 2
    stz.z i
  __b1:
    lda #1
    cmp.z i
    beq __b2
    lda #2
    cmp.z i
    beq __b3
    // A case with no body
    lda #3
    cmp.z i
    beq __b3
    lda #4
    cmp.z i
    beq __b4
    // No case for 0 & 5
    lda #'d'
    ldy.z i
    sta SCREEN,y
  __b6:
    inc.z i
    lda #6
    cmp.z i
    bne __b1
    rts
  __b4:
    lda #'4'
    ldy.z i
    sta SCREEN,y
    bra __b6
  __b3:
    // A case with fall-through
    lda #'3'
    ldy.z i
    sta SCREEN,y
    bra __b4
  __b2:
    // A simple case with a break
    lda #'1'
    ldy.z i
    sta SCREEN,y
    bra __b6
}
