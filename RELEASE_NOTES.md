## DhizukuF v2.1.0 (17)

### New

- **Open with a secret code** (Settings > Security): dial `*#*#3449858#*#*` in the phone app to open
  DhizukuF. Off by default — nothing happens until you turn it on.
- **Hide the app** (Settings > Security): removes the DhizukuF icon from the launcher; the app then opens
  only with the secret code (or from the service notification, if it is on). The switch stays inactive
  until *Open with a secret code* is on, asks for confirmation (and for the screen lock, if you use one),
  and turning the secret code off brings the icon back, so you can never lock yourself out. On a device
  without a phone app (many TV boxes) the switch cannot be turned on, because the code could not be dialed.

- **Android 6.0 support**: the minimum is now API 23 (it was 24), like upstream Dhizuku. DhizukuF itself, the Hub and
  the `dish` command line work from Android 6.0; a few dish commands that need Android 7 or 8 (`reboot`, `suspend`,
  `bugreport`, `owner-info`, `org-name`, `vpn`, `backup`, ...) answer *Not supported on this Android version* there.
- **`.apks` and `.aab` in every release**: `DhizukuF-vX.Y.Z.apks` is a signed APK set built with bundletool
  (`scripts/build-apks.sh`), next to the AAB it comes from. Every language stays in the base split. The CI build makes
  the same files on every push.

- **The journal speaks your language** (Settings > Logs): the messages and results on the log cards and in the
  details window are shown in the language of the app (English and Ukrainian for now; other languages show English).
  The saved log file and the exported text stay in English, so reports are the same for everyone.

### Fixed

- **dish Android version detection**: the terminal client now reads the real Android API level at runtime instead of
  reporting API 0. Its version-aware broadcast discovery now prefers the matching Android variant.
- **Dangerous-command switch coverage**: turning off the VPN or automatic time, changing the time zone,
  disabling backups, and changing the screen-lock timeout now require the switch. The Dhizuku API applies
  the same checks to the corresponding DevicePolicyManager calls.
- **Private command logs**: batch commands are summarized without their arguments, and command output is
  no longer copied into the journal where it could contain settings values or API data.
- **Backup exclusions on Android 12+**: device-to-device transfers now exclude app settings and the
  approval database, matching the existing no-backup behavior on older Android versions.
- **Android 6.0 crashes removed**: the settings, the logs and the dish registry used Direct Boot storage
  (`createDeviceProtectedStorageContext`, Android 7+) without a check, which would have crashed the app at start on
  Android 6. They fall back to the normal storage there. The permission icon has a fallback below Android 7.
  Core library desugaring is on again (Java 8 classes on Android 6).
- **Delegated scopes (Android 8+)**: removing an app tried to clear them on every Android version; the original's
  version check was lost and is back.
- **Data-loss warning counts every user**: the Shizuku activation warning now asks Android (through Shizuku)
  how many other users and profiles exist — secondary users, work profile, clone, Private Space — instead of
  only the profiles of the current user, so it no longer says "0" when other users are present
  ([Dhizuku #359](https://github.com/iamr0s/Dhizuku/issues/359)).
- **Secret code and receiver filter restored**: the dial code of the original Dhizuku was lost in the fork,
  and `DaemonReceiver` synced on *every* device-admin broadcast (each wrong screen-lock attempt included).
  It now reacts only to boot, device-admin and owner-change broadcasts.
- **Build**: the version is read with plain `java.io.File` instead of the internal Kotlin/Native
  `konan` API, which can disappear with a plugin update.
- **Service notification text** no longer tells you to "long press to hide" it (removed in upstream
  Dhizuku too); the text is updated in all languages.
- **Untranslated texts**: the data-loss warning of the Shizuku activation, the service notification,
  the open-source licenses card, the *Security* title and the new options are now translated in all
  languages (Manchu `mnc` still falls back to English for these).
- **Terms** ([docs/TERMS.md](docs/TERMS.md)): new sections on the lockout risk of the screen-lock protection and
  on the removal of other users when a device policy controller is set (as in upstream 2.13.1).
- **Issue forms**: the version hint is `2.1.0 (17)` and the forms point to the current release.
- **Hub: every client got the service of the first one.** The library keeps one service per calling uid and pid, and
  every call through the Compatibility Hub comes from the hub. So the second app got the first app's service: its
  callbacks and version, and when the first app stopped, the remote processes of all the others were stopped too. The
  Hub now sends the real uid and pid of the client, and DhizukuF accepts them only from a hub signed with its own key.
  The journal shows the real app for *connected* / *disconnected*. **Update the Hub too** (the card in Settings does it).
- **Security: the confirmation could be skipped.** If the device had a screen lock but the system could not show the
  prompt at that moment, an approval in the permission dialog and a confirmed change in Settings went through without
  any check. They are now refused and the message *confirmation is not available* is shown.
- **Activation page: endless spinner.** An error while the list of device admins was read left the spinner on
  forever. The list is now empty in that case.
- **Deactivation failed silently.** A refusal of the system was only printed to the system log and the dialog closed as
  if all was done. The error is now shown and saved in the journal.
- **Repeated permission prompts.** The notification permission and the battery exemption were asked again every time
  the screen was recreated (rotation, theme or language change).
- **Shizuku: removing a user** is checked like all the other Shizuku calls, so without Shizuku you get the normal
  message instead of a raw Binder error.
- **Texts**: the word `PLACEHOLDER` at the start of the *dish label* description (English), a corrupted *Retry*
  (Latvian), and an old copy of the dish *not an owner* message that hid the Administrator mode in every language.
  Ukrainian: one word for an app everywhere, *Off* is now *Вимкнено*, changelogs for v2.0.0 and v2.1.0 added.
- **Build**: the keystore file is closed after it is read.

### Updated

- **Dhizuku-API 0.3.0** (upstream Dhizuku 2.13.1): fixes the user service failing to start on Android 8.x and
  reports why a user service failed instead of waiting forever.
- Android Gradle Plugin 9.5.3, Compose 1.12.1, KSP 2.3.14, AndroidHiddenApiBypass 6.2, Gradle 9.9.2.
- QR provisioning code in [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md) now points to **v2.1.0**
  (the signing checksum is unchanged).

### Install

1. Install the APK (and Hub if needed) — or provision a new device with the QR code.
2. Keep Device Owner — or try the **Administrator** card for the limited mode.

## DhizukuF v2.0.0 (16)

### Security

- **Warning before Device Owner activation through Shizuku**: this path skips the "no other users"
  check of ADB, and Android deletes a Private Space (with all its data) when a Device Owner is set.
  DhizukuF now warns, shows how many profiles it found, and asks you to confirm.
- **Tapjacking protection**: the permission dialog ignores touches that pass through another app's
  overlay (and hides overlays on Android 12+), so an overlay cannot trick you into pressing *Allow*.

### Fixed

- **Logs** reload reliably when new entries are written.

- **Correct role in the status message** in 15 languages — "Device Owner", "Profile Owner" or
  "Administrator" is shown instead of a fixed "Owner".
- **Parallel uninstalls / hub installs** no longer time out: each installer result now has its own
  `PendingIntent`.
- **dish**: `uninstall` always reports the real result; an interrupted approval wait answers "denied".
- **Changelogs and release page**: stale upstream changelogs removed, the release page shows only
  the notes of this version.

### New

- **Device Owner via QR code**: scan the code from [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md) on the
  setup screen of a factory-reset device (tap 6 times on the Welcome screen).

### Install

1. Install the APK (and Hub if needed) — or provision a new device with the QR code.
2. Keep Device Owner — or try the **Administrator** card for the limited mode.

## DhizukuF v1.9.0 (15)

### Security

- **Enable dangerous commands now asks for the screen lock** when *Require device
  authentication* is set to *Only on confirmation* or *Both* — the same confirmation as the
  permission dialog's Allow/Refuse/Block. Switching the option off still needs nothing.
- **dish `id`/`whoami`** shows the real app label instead of raw package names.
- **Installer-result spoofing fixed**: the hub install and `dish uninstall` now require an
  unguessable token in the result broadcast — on Android < 13 the receiver cannot be marked
  not-exported, so another app could previously fake the result.

### Fixed

- **dish performance**: repeat commands reuse the terminal label stored in the dish registry —
  no PackageManager lookups on every call.
- **Shizuku activation on Android 12+**: `user_setup_complete` is bypassed during owner
  provisioning (ported from upstream) — works on already-setup devices; a stuck flag self-heals.
- **Service notification off really means off**: the daemon service is not started at all —
  no persistent notification; the API and dish still start on demand.
- **Docs**: minimum Android corrected to 7.0 (API 24); the dangerous-command table lists every
  gated form; `SECURITY.md` matches the actual `dish api` behavior.

### Install

1. Install the APK (and Hub if needed).
2. Keep Device Owner — or try the **Administrator** card for the limited mode.

## DhizukuF v1.8.0 (14)

### Highlights

- **Correct three-mode administration support**: Device Administrator, Profile Owner and
  Device Owner are now gated by what Android really offers — a new `AdminModes` check shows
  the owner-granting cards (Dhizuku / Shizuku / ADB) only where owner provisioning exists,
  keeps the Administrator card everywhere, and documents the per-version limits
  (Android 9+ deprecated admin policies, Android 14+ headless-system-user requirements).
  See [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md).
- **Minimum SDK is now API 24 (Android 7.0)** — required by the Compose and
  androidx.navigation libraries; Android 4.4–6.0 cannot run this UI and is not supported.
- **Administrator can also be granted through Shizuku/Dhizuku**: the Activate page offers
  *Administrator* as a third owner type — the selected app receives the plain device-admin
  right (`setActiveAdmin`, verified before success is reported).
- **dish works in Administrator mode** with exactly the commands a device admin may use;
  owner-only commands still refuse with a clear explanation.

### Fixed

- Activation through Shizuku/Dhizuku now **verifies the real system state** — "granted" is
  shown only when DevicePolicyManager actually reports the right; void/odd return values of
  private APIs no longer cause false success or false failure.
- Private `setDeviceOwner`/`setProfileOwner` are now probed across all known signatures
  instead of guessing by Android version — works on more OEM builds.
- The activation toast names only the requested, actually-achieved state and stays silent
  on failure or when the app already held the right.
- The dish card no longer shows the red "needs owner" warning in Administrator mode.
- `dish help` `~` markers now list only commands a device admin can actually use.
- The Administrator card hides itself once the right is active.
- Crash when the daemon service stopped on old Android (`stopForeground` overload).
- `setActiveAdmin` falls back to the older two-argument signature on old Android builds.

### Install

1. Install the APK (and Hub if needed).
2. Keep Device Owner — or try the new **Administrator** card for the limited mode.
3. Export the updated dish files — the bundled `dish_dhizukuf.dex` changed.
