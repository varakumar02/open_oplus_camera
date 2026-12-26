#!/usr/bin/env -S PYTHONPATH=../../../tools/extract-utils python3
#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

from pathlib import Path

from extract_utils.fixups_lib import (
    lib_fixups,
    lib_fixups_user_type,
)
from extract_utils.main import (
    ExtractUtils,
    ExtractUtilsModule,
)


def lib_fixup_system_ext_suffix(lib: str, partition: str, *args, **kwargs):
    return f'{lib}_{partition}' if partition == 'system_ext' else None


lib_fixups: lib_fixups_user_type = {
    **lib_fixups,
    (
        'libSuperTextWrapper',
        'libXDocProcessSDK',
        'libYTCommon',
        'libmpbase',
    ): lib_fixup_system_ext_suffix,
}

module = ExtractUtilsModule(
    'camera-blobs',
    'oplus',
    lib_fixups=lib_fixups,
    device_rel_path='vendor/oplus/camera',
)

# GitHub refuses files over 100 MB; such blobs are kept as 20 MiB .partNN files that
# vendorsetup.sh joins again in the source tree.
SPLIT_OVER = 95 * 1024 * 1024
PART_SIZE = 20 * 1024 * 1024


def split_large_blobs(root: Path):
    for f in sorted((root / 'proprietary').rglob('*')):
        if not f.is_file() or '.part' in f.name or f.stat().st_size <= SPLIT_OVER:
            continue
        with open(f, 'rb') as src:
            n = 0
            while chunk := src.read(PART_SIZE):
                f.with_name(f'{f.name}.part{n:02d}').write_bytes(chunk)
                n += 1
        f.unlink()
        print(f'split {f.relative_to(root)} into {n} parts')


if __name__ == '__main__':
    utils = ExtractUtils.device(module)
    utils.run()

    split_large_blobs(Path(module.vendor_path))
