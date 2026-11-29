# DhizukuF

[![Downloads](https://img.shields.io/github/downloads/AmakerGame/DhizukuF/total?label=Downloads)](https://github.com/AmakerGame/DhizukuF/releases)
[![Latest](https://img.shields.io/github/v/release/AmakerGame/DhizukuF?label=Latest)](https://github.com/AmakerGame/DhizukuF/releases/latest)
[![License](https://img.shields.io/github/license/AmakerGame/DhizukuF?label=License)](LICENSE)
[![Build](https://img.shields.io/github/actions/workflow/status/AmakerGame/DhizukuF/build.yml?label=Build)](https://github.com/AmakerGame/DhizukuF/actions)

<a href='https://dhizukuf.en.uptodown.com/android' title='Download DhizukuF' >
                <img src='https://stc.utdstc.com/img/mediakit/download-aao-big.png' alt='Download DhizukuF'>
                </a>

**DhizukuF** is a fork of [Dhizuku](https://github.com/iamr0s/Dhizuku) that shares Android **Device Owner** permissions with other apps. It also adds **`dish`** — a Device Owner shell for Termux, `adb shell`, and other terminals (similar to `rish` for Shizuku).

| | |
| --- | --- |
| Package | `com.EdS.DhizukuF` |
| Version | See [`version.properties`](version.properties) |
| Android | 6.0+ |
| License | [GNU GPL v3](LICENSE) |

> [!NOTE]
> Unofficial fork — not affiliated with the original Dhizuku project.
> Upstream README: [docs/README_ORIGINAL.md](docs/README_ORIGINAL.md).

## Downloads

Every [release](https://github.com/AmakerGame/DhizukuF/releases/latest) has:

| File | What it is |
| --- | --- |
| `DhizukuF-vX.Y.Z.apk` | The app. One file, installs everywhere from Android 6.0 |
| `DhizukuF-Hub-vX.Y.Z.apk` | The compatibility hub (see [docs/HUB.md](docs/HUB.md)) |
| `DhizukuF-vX.Y.Z.apks` | Signed APK set made from the bundle with [bundletool](https://github.com/google/bundletool): the base APK plus the variants for Android 10 and 12L. For installers that read `.apks` (SAI, Obtainium with a file source) or `bundletool install-apks --apks=DhizukuF-vX.Y.Z.apks` |
| `DhizukuF-vX.Y.Z.aab` | The Android App Bundle the `.apks` is built from |

The `.apks` is built by `scripts/build-apks.sh` (it also runs on every push), signed with the same key as the APK, and keeps every language
in the base split, so changing the system language later does not need a reinstall.

## Screenshots

<p align="center">
  <img src="screenshots/ScreenshotDhizukuF.png" width="160" alt="Home" />
  <img src="screenshots/ScreenshotSecurity.png" width="160" alt="Security" />
  <img src="screenshots/ScreenshotCustomization.png" width="160" alt="Customization" />
  <img src="screenshots/ScreenshotEditDhizukuF.png" width="160" alt="Edit home layout" />
  <img src="screenshots/ScreenshotLogs.png" width="160" alt="Logs" />
</p>

## Features

- **dish** — Device Owner commands from any shell ([docs/DISH.md](docs/DISH.md))
- **Administrator mode** — standard device-admin rights, no root/ADB ([docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md))
- **App control** — hide, suspend, permissions, restrictions, and more
- **Security** — whitelist, dangerous-commands switch, optional biometrics, secret dial code `*#*#3449858#*#*` and hiding the app icon
- **Customization** — theme, app name/icon, home card order
- **Android TV** — banner and D-pad friendly UI

Full history: [CHANGELOG.md](CHANGELOG.md).

## Download

| Source | Link |
| --- | --- |
| **Uptodown** | [dhizukuf.en.uptodown.com](https://dhizukuf.en.uptodown.com/android) |
| **GitHub Releases** | [Latest](https://github.com/AmakerGame/DhizukuF/releases/latest) |

## Quick start

1. Make DhizukuF the **Device Owner** (or Profile Owner where supported).
2. Open **Terminal (dish)** → **Export dish files**.
3. Run `dish` / `help` from Termux or `adb shell`.
4. Approve the first connection in DhizukuF if asked.

More detail: [docs/DISH.md](docs/DISH.md).

## Documentation

| Topic | Doc |
| --- | --- |
| Administrator mode (limited) | [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md) |
| Device Owner via QR code | [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md#device-owner-via-qr-code-provisioning) |
| dish terminal | [docs/DISH.md](docs/DISH.md) |
| Building from source | [docs/BUILDING.md](docs/BUILDING.md) |
| Customization | [docs/CUSTOMIZATION.md](docs/CUSTOMIZATION.md) |
| Security & logs | [docs/LOGS.md](docs/LOGS.md) |
| Hub (compat) | [docs/HUB.md](docs/HUB.md) |
| Privacy | [docs/PRIVACY.md](docs/PRIVACY.md) |
| Terms | [docs/TERMS.md](docs/TERMS.md) |
| Donate | [docs/DONATE.md](docs/DONATE.md) |

## Links

- [Original Dhizuku](https://github.com/iamr0s/Dhizuku)
- [Dhizuku API](https://github.com/iamr0s/Dhizuku-API)
