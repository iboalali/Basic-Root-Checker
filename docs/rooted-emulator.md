# The rooted emulator

`BRC_api36_magisk` is the emulator with real root: Magisk 25.2 in a patched ramdisk. It is the only way to reach the `Rooted` state and the privileged probes (`magisk -v`, `probeMagiskFiles`). Everything else, every provider and manager included, works on a stock image (see [`root-provider-detection-gaps.md`](root-provider-detection-gaps.md)).

## What it is

| Part | Value |
|---|---|
| AVD | `BRC_api36_magisk` (`~/.android/avd/BRC_api36_magisk.avd`) |
| System image | `~/Android/Sdk/system-images/android-36-magisk/google_apis/x86_64/` (`image.sysdir.1` in the AVD's `config.ini`) |
| Base | A copy of the stock `system-images;android-36;google_apis;x86_64`, revision 7. `system.img` is byte-identical to the stock one |
| Root | `ramdisk.img` patched by `rootAVD`. `ramdisk.img.backup` next to it is the untouched stock ramdisk |
| Magisk | 25.2 (`magisk -v` prints `25.2:MAGISK:R`) |

The image is a **separate copy** on purpose. `rootAVD` patches the `ramdisk.img` it is given in place, so patching the stock image folder would root every AVD built on it.

Root lives in two places, and they behave differently:

- **The ramdisk** (part of the image): `magiskinit` and the `magiskd` daemon. Survives a data wipe.
- **User data**: the Magisk app (`com.topjohnwu.magisk`), `/data/adb/magisk`, and the `su` that Magisk mounts at `/system/bin/su`. Gone after a data wipe.

## Check that it is rooted

```bash
adb -s <serial> shell 'pidof magiskd; ls -l /system/bin/su; pm list packages com.topjohnwu.magisk'
```

All three must answer: a pid, `/system/bin/su -> ./magisk`, and `package:com.topjohnwu.magisk`. `adb shell su -c id` answering `Permission denied` is normal: the shell has no grant, and the app gets its own through Magisk's dialog at runtime. No grants are stored on the emulator.

## After a data wipe

A `-wipe-data` boot (or devicelease's wipe between claims) leaves `magiskd` running but removes the app and `su`. Restore them with:

```bash
devicelease exec BRC_api36_magisk -- scripts/emulator/provision-magisk.sh
```

The script downloads the official Magisk v25.2 APK once (checked against its SHA-256, cached in `~/.cache/basic-root-checker/`), installs it and reboots. After the reboot Magisk sets up `/data/adb` and `su` again, which matches the pre-wipe state exactly. Verified on a copy of the AVD on 2026-11-18. Use the same Magisk version as the ramdisk: the app and `magiskinit` must match.

## Rebuild from scratch

Only needed if the image folder or the AVD is lost. The exact `rootAVD` revision and options of the original build were not recorded, so this recipe has not been run end to end.

1. Copy the stock image to its own folder:

   ```bash
   sdkmanager "system-images;android-36;google_apis;x86_64"
   cp -a ~/Android/Sdk/system-images/android-36/google_apis/x86_64 \
         ~/Android/Sdk/system-images/android-36-magisk/google_apis/x86_64
   mv ~/Android/Sdk/system-images/android-36-magisk/google_apis/x86_64/package.xml \
      ~/Android/Sdk/system-images/android-36-magisk/google_apis/x86_64/package.xml.disabled
   ```

   Renaming `package.xml` keeps the SDK manager from treating the copy as a second install of the same package.

2. Create the AVD on the copy. `avdmanager` only knows SDK packages, so create it from the stock package, then point `image.sysdir.1` in `~/.android/avd/BRC_api36_magisk.avd/config.ini` at `system-images/android-36-magisk/google_apis/x86_64/`.

3. Cold boot it: `devicelease claim BRC_api36_magisk --no-snapshot`.

4. Get `rootAVD` (`git clone https://gitlab.com/newbit/rootAVD.git`). To get Magisk 25.2 instead of the newest release, put the v25.2 APK into the `rootAVD` folder as `Magisk.zip` (a Magisk APK is a zip). Then patch the copy's ramdisk, with the path relative to the SDK root:

   ```bash
   cd rootAVD
   devicelease exec BRC_api36_magisk -- ./rootAVD.sh system-images/android-36-magisk/google_apis/x86_64/ramdisk.img
   ```

   `rootAVD` needs the emulator running and talks to it over `adb`. `devicelease exec` sets `ANDROID_SERIAL`, so it reaches the right one when several are online.

5. Cold boot again and run the check above. If the Magisk app asks for "additional setup", accept it and reboot.

`./rootAVD.sh system-images/android-36-magisk/google_apis/x86_64/ramdisk.img restore` puts the stock ramdisk back from `ramdisk.img.backup`.
