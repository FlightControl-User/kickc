// Standard register interface introduced on the VIC-20.
#include <stdlib.h>

void cbm_k_setlfs(unsigned char channel, unsigned char device, unsigned char command)
{
    asm {
        ldx device
        lda channel
        ldy command
        jsr CBM_SETLFS
    }
}

inline void cbm_k_setnam(const char* filename)
{
    char filename_len = (char)strlen((char*)filename);
    asm {
        lda filename_len
        ldx filename
        ldy filename+1
        jsr CBM_SETNAM
    }
}

unsigned char cbm_k_open(void)
{
    __mem unsigned char status;
    asm {
        jsr CBM_OPEN
        bcs !done+
        lda #0
    !done:
        sta status
    }
    return status;
}

inline void cbm_k_close(unsigned char channel)
{
    // C128, Plus/4 and MEGA65 inspect carry when closing disk channel 15.
    asm {
        lda channel
        clc
        jsr CBM_CLOSE
    }
}

inline unsigned char cbm_k_chkin(unsigned char channel)
{
    char status;
    asm {
        ldx channel
        jsr CBM_CHKIN
        bcs !done+
        lda #0
    !done:
        sta status
    }
    return status;
}

unsigned char cbm_k_chkout(unsigned char channel) {
    __mem unsigned char status;
    asm {
        ldx channel
        jsr CBM_CHKOUT
        bcs !done+
        lda #0
    !done:
        sta status
    }
    return status;
}

inline unsigned char cbm_k_readst(void)
{
    char status;
    asm {
        jsr CBM_READST
        sta status
    }
    return status;
}

char* cbm_k_load(unsigned char flag, char* addr)
{
    __mem char* end;
    asm {
        ldx addr
        ldy addr+1
        lda flag
        jsr CBM_LOAD
        bcc !done+
        ldx #0
        ldy #0
    !done:
        stx end
        sty end+1
    }
    return end;
}

unsigned char cbm_k_save(char* start, char* end) {
    // SAVE expects the address of a caller-owned zero-page pointer in A.
    __zp char* first = start;
    __mem unsigned char status;
    asm {
        lda #first
        ldx end
        ldy end+1
        jsr CBM_SAVE
        bcs !done+
        lda #0
    !done:
        sta status
    }
    return status;
}

unsigned int cbm_k_plot_get(void)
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

unsigned int cbm_k_screen(void) {
    __mem unsigned int size;
    asm {
        jsr CBM_SCREEN
        stx size+1
        sty size
    }
    return size;
}

unsigned char cbm_k_stop(void) {
    __mem unsigned char pressed;
    asm {
        jsr CBM_STOP
        beq !pressed+
        lda #0
        jmp !done+
    !pressed:
        lda #1
    !done:
        sta pressed
    }
    return pressed;
}

void cbm_k_setmsg(unsigned char flags) {
    asm {
        lda flags
        jsr CBM_SETMSG
    }
}
