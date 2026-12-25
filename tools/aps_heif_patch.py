#!/usr/bin/env python3
#
# SPDX-FileCopyrightText: varakumar02
# SPDX-License-Identifier: Apache-2.0
#
"""Make actionSetHeifProcess() in libAPSClient-cmd-jni.so work with this device's libAlgoProcess.so.

Usage: aps_heif_patch.py <libAPSClient-cmd-jni.so> [<output>]

The function hands 48 MP photos to libHeifEncoderWrapper.so. Two changes, both placed in the
block that prints its "enter" debug line:

FIND  looks the parameters up. libAlgoProcess.so calls them X_INT_BASIC_, X_STRING_BASIC_ and
      X_BYTE_BASIC_ARRAY_, the function asks for X_INT_, X_STRING_ and X_BYTEARRAY_. The name
      asked for is the lower bound of the name in the map; all but its last 6 characters
      must match.

struct node { struct node *l, *r, *p; long color; unsigned char key[24]; };
struct node *find(struct node **map, unsigned char *key)
{
	struct node *end = (struct node *)(map + 1), *n = map[1], *best = end;
	const unsigned char *want = *(unsigned char **)(key + 16);
	long len = *(long *)(key + 8), pos = 0;
	while (n) {
		const unsigned char *k = n->key[0] & 1 ? *(unsigned char **)(n->key + 16) : n->key + 1;
		long i = 0;
		while (k[i] == want[i] && k[i]) i++;
		if (k[i] >= want[i]) { best = n; pos = i; n = n->l; } else n = n->r;
	}
	return pos >= len - 6 ? best : end;
}

DUP   gives the wrapper its own copy of the debug data, because the wrapper frees it.

stp x29, x30, [sp, #-16]!
mov x29, sp
cbz x22, 1f          // debug data
mov w0, w19          // its length
bl malloc
cbz x0, 2f
mov x1, x22
mov w2, w19
bl memcpy
2: mov x22, x0
1: ldp x29, x30, [sp], #16
adrp x9, 0x110000    // the replaced instruction
ret
"""
import struct
import sys

SEG = 0x1000  # virtual address minus file offset of the code
ENTER, ENTER_END = 0x8CEF8, 0x8CFF4  # tbz over the debug line, first instruction after it
LOOKUPS = range(ENTER_END, 0x8D5A0, 4)
MAP_FIND = 0x1053B0
CALL = 0x8D5A0  # all parameters are read, the wrapper is not called yet

FIND = bytes.fromhex(
    '2ba840a9 08200091 e9031faa 0d018052 ef0308aa ec0308aa ee0140f9 8e0200b4'
    'cf814039 6f000037 cf850091 02000014 cf1940f9 f0031faa f1697038 40697038'
    '10060091 71000034 3f02006b 60ffff54 3f02006b 100600d1 af319f9a 8c318e9a'
    '2931909a cf010f8b ecffff17 6a1900d1 3f010aeb 00b18c9a c0035fd6'
)
DUP = bytes.fromhex(
    'fd7bbfa9 fd030091 160100b4 e003132a 6ae20194 800000b4 e10316aa e203132a'
    '66e30194 f60300aa fd7bc1a8 29040090 c0035fd6'
)


def branch(op, src, dst):
    return struct.pack('<I', op | ((dst - src) >> 2) & 0x3FFFFFF)


def patch(data):
    b = bytearray(data)

    def put(addr, code, old=None):
        p = addr - SEG
        if old is not None and b[p : p + len(old)] != old:
            raise ValueError(f'unexpected code at {addr:#x}, not the known library')
        b[p : p + len(code)] = code

    find, dup = ENTER + 4, ENTER + 4 + len(FIND)
    assert dup + len(DUP) <= ENTER_END
    put(ENTER, branch(0x14000000, ENTER, ENTER_END), bytes.fromhex('e8070036'))
    put(find, FIND + DUP)
    calls = [a for a in LOOKUPS if b[a - SEG : a - SEG + 4] == branch(0x94000000, a, MAP_FIND)]
    if len(calls) != 12:
        raise ValueError(f'{len(calls)} lookups found, 12 expected')
    for a in calls:
        put(a, branch(0x94000000, a, find))
    put(CALL, branch(0x94000000, CALL, dup), bytes.fromhex('090400f0'))
    return bytes(b)


def apply(src, dst):
    with open(src, 'rb') as f:
        data = patch(f.read())
    with open(dst, 'wb') as f:
        f.write(data)


if __name__ == '__main__':
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    apply(sys.argv[1], sys.argv[-1])
