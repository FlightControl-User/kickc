#if defined(KERNAL_COMPILE_C64_IMPL)

#include <stdlib.h>

void cbm_k_setlfs(char channel, char device, char command)
{
    {asm {
        ldx device
        lda channel
        ldy command
        jsr CBM_SETLFS
    }}
}

inline void cbm_k_setnam(char* filename)
{
    char filename_len = (char)strlen(filename);
    {asm {
        lda filename_len
        ldx filename
        ldy filename+1
        jsr CBM_SETNAM
    }}
}

inline void cbm_k_open()
{
    {asm {
        jsr CBM_OPEN
    }}
}

inline void cbm_k_close(char channel)
{
    {asm {
        lda channel
        jsr CBM_CLOSE
    }}
}

inline unsigned char cbm_k_chkin(char channel)
{
    char status;
    {asm {
        ldx channel
        jsr CBM_CHKIN
        sta status
    }}
    return status;
}

unsigned char cbm_k_getin()
{
    __mem unsigned char ch;
    {asm {
        jsr CBM_GETIN
        sta ch
    }}
    return ch;
}

inline void cbm_k_clrchn() {
    {asm {
        jsr CBM_CLRCHN
    }}
}

inline unsigned char cbm_k_chrin()
{
    char ch;
    {asm {
        jsr CBM_CHRIN
        sta ch
    }}
    return ch;
}

inline unsigned char cbm_k_readst()
{
    char status;
    {asm {
        jsr CBM_READST
        sta status
    }}
    return status;
}

unsigned char cbm_k_load(char* address, char verify)
{
    __mem unsigned char status;
    {asm {
        .byte $db
        ldx address
        ldy address+1
        lda verify
        jsr $ffd5
        bcs !error+
        lda #$ff
        !error:
        sta status
    }}
    return status;
}

unsigned int cbm_k_plot_get()
{
    __mem unsigned char x;
    __mem unsigned char y;
    {kickasm(uses x, uses y, uses CBM_PLOT) {{
        sec
        jsr CBM_PLOT
        stx y
        sty x
    }}}
    return MAKEWORD(x,y);
}

void cbm_k_plot_set(unsigned char x, unsigned char y)
{
    {kickasm(uses x, uses y, uses CBM_PLOT) {{
        ldx y
        ldy x
        clc
        jsr CBM_PLOT
    }}}
}

inline void cbm_k_chrout(char ch)
{
    {asm {
        lda ch
        jsr CBM_CHROUT
    }}
}

#endif