# open_oplus_camera: OplusCamera 4.040.557

OPLUS camera 4.x for AxionOS on the OnePlus 9 / 9 Pro. The current version is on the `aox` branch.
This branch is kept to go back to 4.x and gets no updates.

This repo holds no blobs. They are in the private `open_oplus_camera_blobs` repo, on the branch with
the same name.

## Use

1. Clone this branch to `vendor/oplus/camera` and `aox-cam4` of `open_oplus_camera_blobs` to
   `vendor/oplus/camera-blobs`.
2. Use `aox-cam4` of the device, hardware and vendor repos too: the camera configs belong to the
   camera version.

## Changes in the app

They are already in the blobs and there are no patch files for them, so `extract-files.py` gives the
app without them.

- allow real-time 120fps at every video size in OplusCamera.apk
- let any editor handle the thumbnail menu's Edit action
- open the thumbnail in Glimpse from OplusCamera.apk
- patch OplusCamera.apk for 1080p 120fps, resync from live device
- record Ultra Night Video from the processed preview frames
