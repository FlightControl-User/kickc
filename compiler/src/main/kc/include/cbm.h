/// @file
/// Select the KERNAL interface for this target. Each included header also
/// loads its matching KickC library source.
#if defined(__RT__)
#include <cbm-rt.h>
#elif defined(__CBM2__)
#include <cbm-cbm2.h>
#elif defined(__C64__) || defined(__MEGA65_C64__)
#include <cbm-c64.h>
#elif defined(__C128__)
#include <cbm-c128.h>
#elif defined(__PET2001__)
#include <cbm-pet2001.h>
#elif defined(__PET3008__) || defined(__PET3016__) || defined(__PET3032__) || defined(__PET3032B__)
#include <cbm-pet3032.h>
#elif defined(__PET4016__) || defined(__PET4032__) || defined(__PET4032B__)
#include <cbm-pet4032.h>
#elif defined(__PET8032__) || defined(__PET8096__) || defined(__PET8296__) || defined(__SUPERPET__)
#include <cbm-pet8032.h>
#elif defined(__VIC20__)
#include <cbm-vic20.h>
#elif defined(__PLUS4__)
#include <cbm-plus4.h>
#elif defined(__MEGA65__)
#include <cbm-mega65.h>
#elif defined(__CX16__)
#include <cbm-cx16.h>
#else
#error "Target platform does not support cbm.h"
#endif
