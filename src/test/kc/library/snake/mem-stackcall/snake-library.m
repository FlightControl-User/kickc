# Makefile to compile snake-library
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="snake-library.m"

-D__MEM_STACKCALL__

../snake-library.c
../plot-lib.c
