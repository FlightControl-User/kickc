# Commodore IEEE-488 disk drives

The [IEEE-488 bus](src/main/java/kickc/runtime/diskdrive/ieee/IeeeBus.java) accepts devices 8 through 11. One device number identifies an entire drive cabinet. A dual drive contains two separately mounted mechanisms addressed as `0:` and `1:`.

| Module | Drive | Units | Media |
| --- | --- | --- | --- |
| [C2031](../c2031/) | 2031 | 1 | D64 |
| [C4040](../c4040/) | 4040 | 2 | D64 |
| [C8050](../c8050/) | 8050 | 2 | D80 |
| [C8250](../c8250/) | 8250 | 2 | D82, D80 |
| [C1001](../c1001/) | SFD-1001 | 1 | D82, D80 |

Each model has its own Maven artifact and selects its DOS identification, status format, number of units and accepted media. The [common drive](src/main/java/kickc/runtime/diskdrive/ieee/IeeeDrive.java) handles channels and media changes. The [volume implementation](src/main/java/kickc/runtime/diskdrive/image/DosDisk.java) reads and writes 35-track D64, 77-track D80 and 154-track D82 sector images. It preserves any trailing table of controller error bytes. See the [VICE format descriptions](https://vice-emu.sourceforge.io/vice_17.html) and the [CBM Disk Reference Manual](https://retro-bobbel.de/zimmers/cbm/manuals/drives/Disk_Reference_Manual_%28D9090_D9060_8250_8050_4040_2031%29.pdf).

## Attach media

```java
var bus = new IeeeBus();
var drive = new C8250(8);
drive.mount(0, Path.of("system.d82"), false);
DosDisk.blank(DosDisk.Format.D80, "WORK", "01").create(Path.of("work.d80"));
drive.mount(1, Path.of("work.d80"), true);
bus.attach(drive);
```

The example creates a new file and refuses to replace an existing one. The second disk permits writes. Close the guest file channels and call `bus.flush()` to persist any changes. The drive checks the backing image before replacement and reports conflicting changes. A copied bus shares immutable disk snapshots and retains independent command buffers, channel positions and pending writes.

## Exercise both units from BASIC

```basic
LOAD "$0",8
LIST
OPEN 2,8,2,"1:NOTE,S,W"
PRINT#2,"HELLO"
CLOSE 2
OPEN 2,8,2,"1:NOTE,S,R"
INPUT#2,A$
PRINT A$
CLOSE 2
```

The host CPU and KERNAL use the board's physical IEEE control pins and active-low data lines. Each bus write resolves DAV, NRFD, NDAC and EOI synchronously. DOS supports OPEN, CLOSE, LOAD, SAVE, sequential channels, directory listings and wildcards. Channel 15 implements status, NEW, INITIALIZE, SCRATCH, RENAME, single-file COPY, UJ and U1/U2 direct sector transfers through a `#` channel with B-P positioning.

The IEEE drives operate at the DOS command level. They require no drive ROM. Drive-CPU code execution, cycle-accurate mechanism timing, REL records, copy protection and injected media errors are outside this model. The serial IEC drives retain their own firmware-based implementations.
