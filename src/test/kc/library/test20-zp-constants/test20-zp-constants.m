# Makefile to compile test5-reuse1
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test5-reuse1.m"

-D__ZP_VARCALL__

test20-zp-constants.c
calc-lib.c
