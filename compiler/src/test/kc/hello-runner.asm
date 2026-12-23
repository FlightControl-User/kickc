// hello-runner.asm
// Writes two lines of text to screen RAM and stores bookkeeping in zero page.
// No BASIC stub: load address and entry point are both $0C00.
//
// Assemble:
//   java -jar kickassembler.jar hello-runner.asm -o hello-runner.prg
//
// Run:
//   java -jar KickC-Runtime-Core.jar hello-runner.prg \
//        --dump 'Screen row 0=$0400:$0427'        \
//        --dump 'Screen row 1=$0428:$044F'

*=$0C00

start:
    // ── Copy first message to screen row 0 ($0400) ──────────────────────
    ldx #0
row0:
    lda msg0,x
    beq row0done
    sta $0400,x
    inx
    bne row0           // safety wrap-guard
row0done:
    stx $02            // ZP $02 = length of first message (16)

    // ── Copy second message to screen row 1 ($0428) ──────────────────────
    ldy #0
row1:
    lda msg1,y
    beq row1done
    sta $0428,y
    iny
    bne row1
row1done:
    sty $03            // ZP $03 = length of second message (14)

    // ── Store sentinel and combined length in ZP ─────────────────────────
    lda #$C0           // ZP $04 = magic sentinel
    sta $04
    lda $02
    clc
    adc $03
    sta $05            // ZP $05 = total chars written (16+14=30=$1E)

    brk

// ── Strings ──────────────────────────────────────────────────────────────
msg0:
    .text "HELLO FROM 6502!"
    .byte 0

msg1:
    .text "RUNNER TEST OK"
    .byte 0

