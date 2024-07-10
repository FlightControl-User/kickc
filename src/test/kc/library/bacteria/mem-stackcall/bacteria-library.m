# Makefile to compile bactera-library
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="bacteria-library.m"

-D__MEM_STACKCALL__

../bacteria-library.c
../bacteria-survival.c
../bacteria-environmental.c
../bacteria-mutation.c
../bacteria-reproduction.c
../bacteria-rand.c
