#ifndef KICKC_KERNAL_H
#define KICKC_KERNAL_H

/**
 * @file kernal.h
 * @brief Platform-dispatched CBM KERNAL wrappers.
 */

#if defined(__C64__) || defined(__C128__) || defined(__VIC20__) || defined(__PLUS4__) || defined(__PET8032__) || defined(__CX16__)
#include <c64-kernal.h>
#endif

#if defined(__CX16__)
#include <cx16-kernal.h>
#endif

#endif
