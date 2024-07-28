// Test the stz instruction.
.cpu _65ce02
  // Commodore 64 PRG executable file
.file [name="cpu-csg65ce02-stz.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  .const SIZEOF_STRUCT_RECORD_S = 6
  .const OFFSET_STRUCT_VECTORS_S_HI = 2
  .const OFFSET_STRUCT_RECORD_S_LN = 2
  .const SIZEOF_STRUCT_VECTORS_S = 4
  .label p_record = 0
  .label vbuz1 = 2
  .label vbum1 = $d020
  .label vbsz1 = 3
  .label vbsm1 = $d020
  .label vwuz1 = 4
  .label vwum1 = $d020
  .label vwsz1 = 6
  .label vwsm1 = $d020
  .label vduz1 = 8
  .label vdum1 = $d020
  .label vdsz1 = $c
  .label vdsm1 = $d020
.segment Code
__start: {
    // __export __zp volatile unsigned char vbuz1 = 0
    ldz #0
    stz.z vbuz1
    // __export __mem __address(0xd020) volatile unsigned char vbum1 = 0
    stz vbum1
    // __export __zp volatile signed char vbsz1 = 0
    stz.z vbsz1
    // __export __mem __address(0xd020) volatile signed char vbsm1 = 0
    stz vbsm1
    // __export __zp volatile unsigned int vwuz1 = 0
    tza
    sta.z vwuz1
    sta.z vwuz1+1
    // __export __mem __address(0xd020) volatile unsigned int vwum1 = 0
    sta vwum1
    sta vwum1+1
    // __export __zp volatile signed int vwsz1 = 0
    sta.z vwsz1
    sta.z vwsz1+1
    // __export __mem __address(0xd020) volatile signed int vwsm1 = 0
    sta vwsm1
    sta vwsm1+1
    // __export __zp volatile unsigned long vduz1 = 0
    sta.z vduz1
    sta.z vduz1+1
    lda #<0>>$10
    sta.z vduz1+2
    lda #>0>>$10
    sta.z vduz1+3
    // __export __mem __address(0xd020) volatile unsigned long vdum1 = 0
    tza
    sta vdum1
    sta vdum1+1
    lda #<0>>$10
    sta vdum1+2
    lda #>0>>$10
    sta vdum1+3
    // __export __zp volatile signed long vdsz1 = 0
    tza
    sta.z vdsz1
    sta.z vdsz1+1
    lda #<0>>$10
    sta.z vdsz1+2
    lda #>0>>$10
    sta.z vdsz1+3
    // __export __mem __address(0xd020) volatile signed long vdsm1 = 0
    tza
    sta vdsm1
    sta vdsm1+1
    lda #<0>>$10
    sta vdsm1+2
    lda #>0>>$10
    sta vdsm1+3
    jsr main
    rts
}
main: {
    // vectors.lo[0] = 0
    ldz #0
    stz vectors
    // vectors.hi[0] = 0
    stz vectors+OFFSET_STRUCT_VECTORS_S_HI
    // vectors.lo[1] = 0
    stz vectors+1
    // vectors.hi[1] = 0
    stz vectors+OFFSET_STRUCT_VECTORS_S_HI+1
    // setvector(0, 0, 0)
    ldx #0
    jsr setvector
    // setvector(1, 0, 0)
    ldx #1
    jsr setvector
    // setrecord(p_record, 0, 0)
    lda #<records
    sta.z setrecord.p_record
    lda #>records
    sta.z setrecord.p_record+1
    jsr setrecord
    // setrecord(p_record+6, 0, 0)
    lda #<records+6*SIZEOF_STRUCT_RECORD_S
    sta.z setrecord.p_record
    lda #>records+6*SIZEOF_STRUCT_RECORD_S
    sta.z setrecord.p_record+1
    jsr setrecord
    // }
    rts
}
// void setvector(__register(X) char i, char lo, char hi)
setvector: {
    // vectors.lo[i] = lo
    lda #0
    sta vectors,x
    // vectors.hi[i] = hi
    sta vectors+OFFSET_STRUCT_VECTORS_S_HI,x
    // }
    rts
}
// void setrecord(__zp($10) struct record_s *p_record, unsigned int n, unsigned long ln)
setrecord: {
    .label p_record = $10
    // p_record->n = n
    lda #0
    tay
    sta (p_record),y
    tya
    iny
    sta (p_record),y
    // p_record->ln = ln
    ldy #OFFSET_STRUCT_RECORD_S_LN
    sta (p_record),y
    iny
    sta (p_record),y
    iny
    sta (p_record),y
    iny
    sta (p_record),y
    // }
    rts
}
.segment Data
  records: .fill 6*$a, 0
  vectors: .fill SIZEOF_STRUCT_VECTORS_S, 0
