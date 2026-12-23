# Makefile to compile printf-library
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="printf-library.m"

-D__MEM_STACKCALL__

../printf-library.c
../printf-lib.c
