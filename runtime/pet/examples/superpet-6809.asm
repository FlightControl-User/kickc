; Motorola 6809 source for superpet-6809.s19
        org     $1000
start   ldx     #$8000
        lda     #$20
clear   sta     ,x+
        cmpx    #$87d0
        bne     clear
        ldx     #$8000
        ldd     #$3638
        bsr     pair
        ldd     #$3039
        std     ,x
done    bra     done
pair    std     ,x++
        rts
        end     start
