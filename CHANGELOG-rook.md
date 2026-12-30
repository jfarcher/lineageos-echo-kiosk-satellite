# Echo Spot (1st gen) changelog

All notable changes to the Echo Spot (1st gen) (`rook`) image are documented here. The [Echo Dot (2nd gen)](CHANGELOG-biscuit.md), [Echo Show 5 (1st gen)](CHANGELOG-checkers.md), [Echo Show 5 (2nd gen)](CHANGELOG-cronos.md) and [Echo Show 8 (1st gen)](CHANGELOG-crown.md) have their own.

## 2026.12.10 - 2026-12-30

### Fixed
- **A Wi-Fi country for the Spot.** Android never gave the Spot's Wi-Fi a country, so its Broadcom driver stayed on its worldwide rules, which leave some 5 GHz channels off: a network on channel 108 did not show up, while one on channel 52 did. `adb shell settings put global wifi_country_code GB`, with your own country, now gives the driver that country's rules, and `settings delete global wifi_country_code` goes back to the worldwide ones. See [Network](docs/echo-spot.md#network). The change to Android is the one upstream made for the Echo Dot (2nd gen).

## 2026.12.9 - 2026-12-30

### Added
- **Kiosk Satellite knows the Spot.** Kiosk Satellite took the Spot for an Echo Show, so it added no microphone base gain and the Spot heard about 12 dB quieter than an Echo Show 5. It also named the image LineageOS for the Echo Show and linked to the upstream repository, which has no Spot releases. The image now describes itself to Kiosk Satellite as a [custom ROM](https://kiosksatellite.com/docs/custom-roms/): its name, version and this repository, a screen and no battery, 12 dB of microphone base gain, the Vertical Now Playing layout on a fresh install and the microphone settings Kiosk Satellite pins on the Echo images. System updates still come from this repository, now through Kiosk Satellite's custom ROM update interface, and Kiosk Satellite's **ROM update feed URL** setting points them at your own server. See [How Kiosk Satellite knows the Spot](docs/echo-spot.md#how-kiosk-satellite-knows-the-spot). From Peter Meiser's Spot fork.

### Changed
- **Bluetooth reads the controller's LE capabilities more safely** (from [kiosk-satellite#2230](https://github.com/jxlarrea/kiosk-satellite/issues/2230)). The Spot's Bluetooth configuration already asked its Broadcom controller for its BLE vendor capabilities (`BLE_VND_INCLUDED`), which the other Echos only do now. The Bluetooth stack now also copes with a controller that rejects the request or gives a shorter answer, and reports Bluetooth 5 advertising sets when the controller has them. Multi-advertising for iBeacon broadcasting in Kiosk Satellite and offloaded BLE scan filters depend on what the Spot's controller reports. From upstream.

## 2026.12.8 - 2026-12-26

### Fixed
- **pryond loads Pryon libraries with extra dependencies** ([kiosk-satellite#2146](https://github.com/jxlarrea/kiosk-satellite/issues/2146)). pryond loaded a fixed list of 14 helper libraries before `libpryon.so`, so a Pryon dump from a newer Fire OS build that also linked `libace_common.so` and `libacenna_client.so` reported `"available":true` in `pryond status` and then failed to load. pryond now reads each library's `DT_NEEDED` dependencies directly, reports any missing dependency in `pryond status`, loads every non-system dependency from `/data/pryon/lib` in order and writes load errors to logcat under `pryond`. From upstream.

## 2026.12.7 - 2026-12-23

### Fixed
- **The Spot never goes to sleep** ([kiosk-satellite#2108](https://github.com/jxlarrea/kiosk-satellite/issues/2108)). If Android put an Echo to sleep with its screen off, the microphones delivered no audio afterward until it restarted. That was found on the Echo Shows, whose microphones reach Android the same way as the Spot's. The image now holds a wake lock from boot, so Android can no longer put the Spot to sleep. The screen still turns off as before. From upstream.

## 2026.12.5 - 2026-12-22

### Changed
- **No battery.** The Spot has no battery, but the kernel reported one that was always present, full and Li-ion, so Android and apps such as Kiosk Satellite saw a battery at 100%. The kernel now reports no battery present, and Android treats the Spot as a device without one. It still reads as plugged in to its power adapter. Settings no longer has a Battery entry, which only said "Problem reading your battery meter".

## 2026.12.4 - 2026-12-22

### Fixed
- **The Spot starts with a cable in the 3.5 mm jack** ([#102](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/102)). With something plugged into the jack at power on, the Spot stayed on the boot logo. The kernel's jack driver turned its interrupt on before it was ready to handle it, and the interrupt fired again and again without the driver ever finishing its start. The driver now finishes its setup first. It was reported and tested on an Echo Show 5 (1st gen), which uses the same driver, and the Spot's device tree turns that driver on in the same way. From upstream.
- **The camera HAL no longer leaks memory each time the camera opens** ([#101](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/101)). Every time an app opens the camera, MediaTek's camera HAL allocated a 2.5 kB block for the reply and never freed it, so `camerahalserver` grew on every camera open, such as each time the screensaver started with motion detection on. The same leak occurred when the camera's characteristics were read. The shim `camerahalserver` loads now has both blocks freed once the reply is sent. From upstream.

## 2026.12.3 - 2026-12-20

### Added
- **Kiosk Satellite can hear another microphone** ([#98](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/98)). Kiosk Satellite always heard microphone 0. `echo_service mic <number>` now picks which of the Spot's four microphones it hears, and `echo_mic_test` shows each one's level. The audio stays raw, only the order of the channels changes. See the Volume section of [docs/echo-spot.md](docs/echo-spot.md). From upstream.
- **`.local` names resolve over mDNS** ([#79](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/79)). Android 11 sent every lookup to the DNS servers, so `homeassistant.local` only resolved with a DNS record for it and Kiosk Satellite could not reach `http://homeassistant.local:8123`. The image now carries the mDNS lookup Android 13 added: Android asks the devices on the local network for a name that ends in `.local` and waits up to 2 seconds for an answer. If none comes, the lookup goes to the DNS servers as before. [Network](docs/echo-show-5.md#network) has the details and how to turn it off. From upstream.

### Fixed
- **The Spot no longer restarts with a kernel panic in the SPI driver** ([#78](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/78)). The microphones reach Android over SPI at about 290 interrupts a second. When a transfer timed out and its interrupt arrived late, the kernel's SPI driver read a message that was already gone and the Spot restarted with the boot reason `kernel_panic`. It was reported on an Echo Show 8 (1st gen), which uses the same driver. The driver now ignores an interrupt that no transfer waits for and cleans up after a timed out transfer. From upstream.
- **The microphones keep working after a failed SPI transfer.** The audio driver stopped reading the microphones at the first failed transfer and only started again when the stream was reopened. It now tries again and loses only that one frame. From upstream.

## 2026.12.2 - 2026-12-05

### Fixed
- **A wake word no longer goes silent after many detections** ([#77](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/77)). Amazon's wake word engine stops a model's decoder when it reports too many detections and near misses in a short time, 12 in about half a minute. pryond ignored that, so the model heard nothing more until Voice Satellite was turned off and on, while the other models kept working. pryond now starts the decoder again within a fraction of a second. It also writes the engine's errors and every such restart to logcat under the `pryond` tag, where they were lost before. From upstream.

## 2026.12.1 - 2026-12-01

### Fixed
- **No notification sound after a Kiosk Satellite update** ([#70](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/70)). Kiosk Satellite is the device owner and updates itself. After each update, Android posted an "App updated by your admin" notification on a high importance channel, which played the notification sound. Android no longer posts this notification when the device owner installs, updates or uninstalls an app. From upstream.

### Changed
- **No charging sound.** The Spot has no battery, so Android's charging sound is now off. A fresh install has it off, and EchoService turns it off once on a Show that is already set up. Settings > Sound turns it back on. From upstream.

## 2026.11.5 - 2026-11-30

### Added
- **Wi-Fi setup on the screen.** With no Wi-Fi network saved, Android's Wi-Fi picker opens a few seconds after boot, so the Spot can join Wi-Fi without adb. Once it connects, the Spot goes to the home screen and Kiosk Satellite installs as before. The picker opens again after two minutes if it is closed without connecting. A Spot with a saved network, including one joined with `echo_service wifi connect`, never sees it.

### Changed
- **Settings shows the release as the build number**, such as Kiosk Satellite Edition 2026.11.5, instead of Android's whole build description with `userdebug` and `test-keys` in it.

### Fixed
- **The nightly storage trim runs once a night** ([#69](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/69)). Since the trim was turned on in 2026.11.2, it ran every 10 seconds from 3 AM to 4 AM, about 360 times a night. After a trim, Android schedules the next one 10 seconds later during that hour and counts on the device no longer being idle to end the loop. The image had removed that condition so the trim could run at all. Android now schedules the next trim for 3 AM the following day. The repeated trims freed nothing and wrote nothing, so they did no harm to the storage. From upstream.

## 2026.11.4 - 2026-11-28

### Changed
- **The guide explains Android's Private DNS** ([#63](https://github.com/jxlarrea/lineageos-echo-kiosk-satellite/issues/63)). When the router hands out a public DNS server such as 8.8.8.8 next to the local one, Android can send every lookup to the public server, and a Home Assistant name only the local server knows then resolves to its public address. The Network section of [docs/echo-spot.md](docs/echo-spot.md) shows how to check which servers Android picked and how to turn Private DNS off. From upstream.
- **The voice capture sources record the raw microphone** ([kiosk-satellite #1622](https://github.com/jxlarrea/kiosk-satellite/discussions/1622)). An app that recorded on Android's voice communication or voice recognition source got Amazon's VoIP or ASR pipeline instead of microphone 0. Android now opens both sources as a plain microphone capture, the raw microphone 0 that Kiosk Satellite records on. From upstream.

## 2026.11.3 - 2026-11-15

Improvements from  [Peter Meiser's](https://github.com/meiser79) [fork](https://github.com/meiser79/lineageos-echo-kiosk-satellite), where they were tested on a Spot.

### Fixed
- **The camera's colour.** The camera software, which comes from the Echo Show 5 (1st gen), never got the Spot's tuning, so pictures were grey and too bright by day and red in dim light. The camera now uses the Show 5's tuning with the Spot sensor's own gains, exposure and white balance. The black level is corrected, so a covered lens is black instead of red. Colour noise is lower, and exposures are longer in dim light.
- **Bluetooth stays up.** The Bluetooth chip went to sleep with no way to wake it, so Bluetooth restarted each time Kiosk Satellite's Bluetooth proxy started a scan. The chip now stays awake.
- **Bluetooth audio plays to headphones and speakers.** The Spot connected to them but kept playing through its own speaker, and could only receive audio from phones. It now does both.
- **No Bluetooth audio stutter while scanning.** Android's balanced scan holds back Bluetooth audio for a second at a time on the Spot's chip. EchoService now sets 30 ms scan windows every 120 ms on a fresh install.
- **Wi-Fi no longer drops every minute or two.** The Wi-Fi driver sends log data the Wi-Fi HAL did not expect, and the HAL crashed reading past it.

### Changed
- **Amazon's voice processing passes the microphones through.** Its ASR and Voice pipelines no longer change the audio before Kiosk Satellite hears it, as on the Echo Show 5. The noise suppression setting is no longer set, since the Spot has no EchoParts.
- **Android's usual button.** The Spot has no privacy chip, so a short press turns the screen on and off and holding it opens the power menu. `echo_service button` no longer mentions a privacy chip on the Spot.
- **The Echo Spot guide.** [docs/echo-spot.md](docs/echo-spot.md), with Spot sections in the unlocking and TWRP guides.

## 2026.11.2 - 2026-11-14

### Changed
- **The nightly storage trim runs.** Android's storage maintenance, which trims `/data` and `/cache`, waited for the device to be idle and charging, which an Echo never is. It now runs once a day at 3 AM, which helps the eMMC spread wear. From upstream.
- **No more error report every 30 minutes.** The kernel has no per-app network statistics, so Android's statistics poll failed and wrote an error report to storage each time. Android now reports empty statistics there. From upstream.
- **No lock sound.** With the lock screen off, Android still played its lock sound at every boot and each time the screen turned off. Settings > Sound turns it back on. From upstream.

## 2026.11.1 - 2026-11-10

### Added
- **Echo Spot (1st gen) on LineageOS 18.1, not yet tested on hardware.** The repository carries the amazon-oss `rook` device and vendor trees by R0rt1z2 and bengris32 in `sources/`, with the Kiosk Satellite Edition layer on top: EchoService, Kiosk Satellite on first boot, pryond, system updates and the Kiosk Satellite boot animation. The model reads Echo Spot (KS). EchoService names the Spot `echo-spot-ks` and the end of its serial on the network.
- **The Spot's proprietary files come from a pinned commit.** `scripts/extract-rook-blobs.sh` downloads them from amazon-oss's `android_vendor_amazon_rook` and checks each against `blobs/rook/proprietary.sha256`.
- **The Broadcom Wi-Fi module.** `kernel/amazon/bcmdhd` joins the manifest, pinned in `lock.xml`.

### Not done yet
- The microphone and echo canceller values are the Echo Show 5 (2nd gen)'s and need tuning on a Spot.
- The button: how the Spot's privacy circuit reacts to a short and a long press is unknown, so neither `ro.echo.privacy_hold` nor `ro.echo.button_long_press` is set.
- Double tap to wake: the Spot's touch driver already has wake on touch. Whether a double tap is needed is untested.
- The guide, unlocking steps (amonet-rook) and the README entry.
