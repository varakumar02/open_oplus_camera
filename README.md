# open_oplus_camera: OplusCamera 5.045.451

OPLUS camera 5.x for AxionOS on the OnePlus 9 / 9 Pro. The current version is on the `aox` branch.
This branch is kept to go back to 5.x and gets no updates.

This repo holds no blobs. They are in the private `open_oplus_camera_blobs` repo, on the branch with
the same name.

## Use

1. Clone this branch to `vendor/oplus/camera` and `aox-cam5` of `open_oplus_camera_blobs` to
   `vendor/oplus/camera-blobs`.
2. Use `aox-cam5` of the device, hardware and vendor repos too: the camera configs belong to the
   camera version.

## Changes in the app

The changes are in `patches/` (camera app) and `patches-sdk/` (camera unit SDK). `extract-files.py` applies them to the
stock files and writes the result to `vendor/oplus/camera-blobs`.
