# Changelog

All changes of DhizukuF compared to upstream [Dhizuku](https://github.com/iamr0s/Dhizuku).
The newest changes are at the top.

## 2.1.0 (17)

### New
- **Open with a secret code** (Security): the dial code `*#*#3449858#*#*` of the original Dhizuku opens
  DhizukuF again. It is **off by default** and the code does nothing until the switch is on.
- **Hide the app** (Security): switches every launcher entry off (`AppearanceManager.hide`), the activity stays
  enabled so the secret code and the service notification still open it. The switch is inactive until
  *Open with a secret code* is on; a confirmation dialog explains how to open the app, and the screen-lock
  prompt applies as for other Security changes. Turning the secret code off while the app is hidden shows the
  app first. Devices without `FEATURE_TELEPHONY` cannot turn hiding on (no way to dial the code). Customization (name / icon) is saved while hidden and applied when the app is shown again; on
  start `AppearanceManager.restore` keeps the entries off instead of bringing one back.

- **Journal translated** (`ui/page/settings/logs/LogText.kt`): `Context.localizedLog()` maps the saved English texts
  (and the owner status, exit code, internal error and crash patterns) to string resources (`log_msg_*`,
  `log_owner_*`; English and Ukrainian). The file and the export keep the English text. The *Event* field of the
  details window shows the translated title.

### New (build)
- **minSdk 23 (Android 6.0)**: `minSdk` 24 -> 23 in `app` and `hub`; `tools:overrideLibrary` for `androidx.navigation*`
  and `rikka.shizuku.api` is back (same list as upstream Dhizuku); core library desugaring (`desugar_jdk_libs` 2.1.5) is
  back for the Java 8 classes the code and the dish engine use (`ConcurrentHashMap.newKeySet`, `Map` default methods).
  Found with a diff of the public SDK of API 23 and API 34 against every call in `app/src` (see below).
- **`.apks` + `.aab`**: `scripts/build-apks.sh` builds a signed APK set from the bundle with bundletool 1.18.3 (pinned
  by SHA-256, passwords through files, same key choice as Gradle) and checks that `toc.pb` and the base APK are in it.
  `release.yml` attaches `.apks` and `.aab` to the release, `build.yml` uploads them with every build.
  `bundle { language { enableSplit = false } }` keeps all languages in the base split (sideloaded sets only install
  the device language otherwise).

### Fixed
- **Android 6 crashes**: `Context.devicePrefs` (settings, dish registry) and `LogManager.store()` used
  `isDeviceProtectedStorage` / `createDeviceProtectedStorageContext` / `moveSharedPreferencesFrom` (API 24) unguarded:
  `NoSuchMethodError` at the first settings read. API 23 uses the normal storage (nothing is locked there).
- **`AppRepoImpl.clearDelegatedScopes`** lost the `SDK_INT < O` check of the original (`setDelegatedScopes` is API 26);
  the `NoSuchMethodError` was swallowed by `runCatching` but the call was made on 24-25 as well.
- **dish**: `reboot`, `suspend`, `unsuspend`, `is-suspended`, `bugreport`, `owner-info`, `org-name`, `vpn` (API 24),
  `backup`, `lock-task status` (API 26), `restriction has|list` (API 24) now answer *Not supported on this Android
  version* below their level, instead of failing with a reflection error (`MIN_API` in `DishCommands`).
- **Home**: *Remove Profile Owner* uses the hidden method by reflection on Android 6 (public since API 24).
- **Permission icon**: `ic_original_foreground` lived only in `drawable-v24`; moved to `drawable`.
- **Data-loss warning**: the number of other users came from `UserManager.userProfiles`, which lists only the
  profiles of the current user. `UserService.getActiveUserCount()` now asks `IUserManager` through Shizuku
  (excluding partial, dying and pre-created users, like Android's own count) and falls back to the old count.
  Label translated again in all languages ("Other users and profiles found ...").
- **`DaemonReceiver`**: it had no action filter, and `DhizukuDAReceiver` forwards every device-admin broadcast
  to it, so each lock-task / password-failed event started a full `DhizukuState.sync`. Only boot,
  device-admin and owner-changed broadcasts sync now. The receiver is exported again for the dial code.
- **Build**: `app/build.gradle.kts` used `org.jetbrains.kotlin.konan` (Kotlin/Native internals) to read
  `version.properties`; it uses `java.util.Properties` again.
- **Service notification text**: the "long press to hide" sentence is removed in all 33 languages (upstream
  removed it in 2.13.0 together with opening the app on tap).
- **Translations**: 11 untranslated keys (service notification, licenses card, Material 3 icon description,
  data-loss warning, `error_set_administrator`) and the *Security* title are translated in all languages;
  all new texts are translated in every language except Manchu (`mnc`).
- **TERMS.md**: lockout-risk and user-removal sections (upstream 2.13.1); `.gitignore` ignores
  `gradle/gradle-daemon-jvm.properties`.
- **Issue forms**: stale version hint `1.5.0 (8)` replaced by `2.1.0 (17)`; the "latest release" checkboxes
  name v2.1.0.
- **Hub**: `HubProvider` adds the real caller (`dhizukuf_real_uid`, `dhizukuf_real_pid`) to the forwarded extras.
  `MyDhizukuProvider.call()` keeps one service per real client for a hub signed with our key (package
  `com.rosan.dhizuku`, `checkSignatures` match) instead of one for `hubUid:hubPid`, and logs the real uid. Everything
  else goes to `DhizukuProvider.call()` unchanged, so an old hub or the original Dhizuku behave as before.
- **AuthGate / permission dialog**: `DeviceAuth.lockedButUnavailable()` (a screen lock exists, the prompt cannot be
  shown) refuses the action when a confirmation is required, instead of treating it as "no lock".
- **ActivateViewModel.collectData**: any exception gives an empty list; `SecurityException` is caught too.
- **HomePage**: a failed deactivation is shown, logged and written to the journal.
- **MainActivity**: `started` survives a recreation (`onSaveInstanceState`).
- **ShizukuUserService.removeUser** goes through `requireShizukuPermissionGranted`. Chinese comments translated.
- **Resources**: `PLACEHOLDER` removed from `show_dish_label_desc`; corrupted `retry` in `values-lv`; the 22
  `translatable="false"` strings are no longer copied into the 32 locale files (the stale `dish_err_not_owner` copy
  overrode the default); Ukrainian terminology and `auth_mode_off`; Ukrainian changelogs 16 and 17.
- **Gradle**: the keystore stream is closed (`use`) in `app` and `hub`.

### Updated
- **Dhizuku-SERVER_API 0.2.0 -> 0.3.0** (what upstream Dhizuku 2.13.1 changed): user service start-up on Android 8.x and
  a reported reason when a user service fails to start. No code change was needed, `MyDhizukuService` still
  matches the library.
- AGP 9.4.1 -> 9.5.3, Compose 1.11.4 -> 1.12.1, KSP 2.3.12 -> 2.3.14, AndroidHiddenApiBypass 6.1 -> 6.2,
  Gradle 9.8.1 -> 9.9.2 (the set used by upstream Dhizuku 2.13.0).
- QR provisioning code and documentation now for v2.1.0 (`docs/images/provisioning-qr-v2.0.0.png` keeps the
  previous code).

## 2.0.0 (16)

### Security
- **Warning before Device Owner activation through Shizuku**
  ([Dhizuku #359](https://github.com/iamr0s/Dhizuku/issues/359)): the Shizuku path skips Android's
  "no other users" check that ADB enforces, and a device with a Device Owner cannot keep a Private
  Space — Android deletes it with all its data. The Activate page now shows a warning (with the number
  of profiles found on the device) and asks for confirmation before it continues. Translated in
  English, Ukrainian and Russian.
- **Tapjacking protection for the permission dialog**: nothing guarded the Allow / Refuse / Block dialog
  against another app's overlay, so a window on top could trick the user into granting Device Owner
  power. The dialog and its activity now drop touches that pass through an overlay
  (`filterTouchesWhenObscured`) and, on Android 12+, hide overlay windows (`HIDE_OVERLAY_WINDOWS`).

### Fixed
- **Logs screen**: the "journal changed" counter was updated with a non-atomic read-modify-write from
  several threads, so a change could be missed and the list not reload. It is now updated atomically.
- **Role in the status message**: in 15 translations (he, fr, it, cs, id, vi, fa, fil, nb, lv, zh-CN,
  nb-NO, ar, pl, pt) `home_status_owner_granted` had no `%1$s`, so the toast and the status card
  always said "Owner", even for Profile Owner. The role name is now inserted like in the other languages.
- **Parallel uninstalls / hub installs**: the installer-result `PendingIntent` used request code 0.
  `Intent.filterEquals` ignores extras, so two operations at the same time shared one `PendingIntent` and
  the second token replaced the first — the first one then ended with a timeout. Every call now has its
  own request code (`CompatHub`, `dish uninstall`).
- **dish uninstall**: a failing `unregisterReceiver` can no longer hide the real result.
- **dish approval wait**: an interrupted wait now answers "denied" (and drops the pending entry) instead
  of throwing out of the Binder call.
- **F-Droid / fastlane changelogs**: `16.txt`, `17.txt` and `19.txt` in all locales were left over from the
  upstream Dhizuku and would have been shown for DhizukuF versionCodes 16, 17 and 19. They are removed;
  `16.txt` is now the real 2.0.0 changelog.
- **Release workflow**: the GitHub release body is now only the section of the released version, not the
  whole `RELEASE_NOTES.md` history.

### Docs
- **Device Owner via QR code**: new section in `docs/ADMINISTRATOR.md` with the provisioning QR code
  for 2.0.0 (the signature checksum matches the signing certificate in `keystore/debug.jks`). The code of
  1.9.0 is kept as `docs/images/provisioning-qr-v1.9.0.png`.

## 1.9.0 (15)

### Security
- **Enable dangerous commands now asks for the screen lock** when *Require device authentication* is
  set to *Only on confirmation* or *On confirmation and when opening the app* — the same confirmation
  as the permission dialog's Allow/Refuse/Block. Switching the option off still needs nothing.

### Fixed
- **Docs**: the minimum Android version is corrected to **7.0 (API 24)** in `README.md`,
  `docs/DISH.md` and `docs/HUB.md` — it always was 24 (`minSdk`), the floor set by Jetpack Compose and
  androidx.navigation.
- **AuthGate**: `confirm()` now shares the fail-closed path of `confirmAlways()` — when the system
  prompt cannot be shown the action is denied instead of passing silently.
- **dish `id`/`whoami`**: the `app:` line showed raw package names; it now resolves the real app
  label (with the stored dish-registry label as fallback).
- **dish install/uninstall result spoofing**: `CompatHub` and `dish uninstall` now require an
  unguessable token in the installer-result broadcast — on API < 33 the receiver cannot be marked
  not-exported, so another app could previously fake the result.
- **Docs**: `docs/DISH.md` dangerous-command table now lists every gated form (`wipe`, `uninstall`,
  `lock-task`, `vpn`, `time`, `ime`, `adb-wifi`), the Device-Owner-only command list matches
  `DEVICE_OWNER_ONLY`, and `SECURITY.md`/`DISH.md` no longer claim `dish api` keeps refusing
  catastrophic calls while dangerous commands are on (it does not — approved terminals are trusted).
- **dish performance**: repeat commands reuse the terminal label stored in the dish registry instead
  of doing PackageManager lookups on every call.
- **Shizuku activation on Android 12+**: the `user_setup_complete` flag is now bypassed during
  Device/Profile Owner provisioning (ported from upstream) — owner activation via Shizuku works on
  already-setup devices; a stuck flag is restored on the next app start.
- **Service notification off really means off**: with *Service notification* disabled the daemon
  service is no longer started at all — no persistent notification; the API and dish still start
  on demand.

## 1.8.0 (14)

### Added
- **Administrator activation through Shizuku/Dhizuku**: the Activate page owner-type menu now
  offers *Administrator* — the picked app gets the plain device-admin right via the private
  `setActiveAdmin` call (the `dpm set-active-admin` equivalent), verified with `isAdminActive`
  before reporting success. With a two-argument fallback for older Android builds.
- **Android version gating for the three administration modes**: a new `AdminModes`
  capability object decides which modes the OS can actually provide. Owner-granting cards
  (Dhizuku / Shizuku / ADB) are shown only when owner provisioning exists; the
  Administrator card stays available on every version. See the compatibility table in
  [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md).
- **Minimum SDK lowered to API 24 (Android 7.0)** — the floor set by Jetpack Compose and
  androidx.navigation. API 19–23 cannot run this UI and is not supported.

### Fixed
- **dish card on the home screen**: the red "needs owner" warning no longer shows in
  Administrator mode; a neutral note explains the limited command set instead (all locales).
- **dish `~` markers corrected**: only commands a device admin can really use are marked
  (lock, wipe, camera, info commands, `settings`, `api`); app-management commands that need
  an owner are no longer advertised for Administrator.
- **Administrator card** is hidden once the right is active (the status widget shows it).
- **`DhizukuState`**: owner-state reads are guarded so a missing platform method cannot
  crash the sync.
- **`DaemonService`**: `stopForeground` crash fixed for API < 24 (the `int` overload does
  not exist before API 24).
- **dish**: `dish_dhizukuf.dex` rebuilt for the corrected admin command markers;
  `build.sh` dex min-api lowered to 21.

## 1.7.0 (13)

### Added
- **Administrator mode**: the standard Android device administrator right, activated from the new
  home card (system toggle, no root/ADB). The status card now distinguishes three states —
  Device Owner, Profile Owner and Administrator (the most limited). dish and the Dhizuku API now
  work in Administrator mode and expose exactly the calls a device admin is allowed to make;
  owner-only commands still answer "needs Device Owner". `dish help` marks admin-capable commands
  with `~`, `dish status` shows the Administrator state, and `dish_dhizukuf.dex` was rebuilt.
  Password-monitor callbacks are logged as "Security alert"; see
  [docs/ADMINISTRATOR.md](docs/ADMINISTRATOR.md).
- Dhizuku-API updated to **2.7.0** (Dhizuku-SERVER_API 0.2.0): lock-task mode events are forwarded
  to API clients.
- Strings for Administrator mode in all locales.

### Changed
- Dangerous-call blocking now also covers `removeActiveAdmin`, `setDeviceOwner`, `setProfileOwner`,
  `setActiveAdmin`, `clearDeviceOwner`, `forceRemoveActiveAdmin` in both the Dhizuku API path
  (`DangerousCalls`) and `dish api` (`DENIED_METHODS`). They stay blocked until *Enable dangerous
  commands* is switched on.

### Fixed
- **Security page**: fixed a syntax error that broke the build of the Security screen.
- **Home screen**: the *Settings* and *Security* cards were hidden in Administrator mode — they
  are now shown for Device Owner, Profile Owner and Administrator alike.
- **Activate / App management pages**: fixed missing `ui.theme.plus` import that broke compilation
  of `PaddingValues` padding.

## 1.6.0 (12)

### Fixed
- Material 3 adaptive icon: original BinTianqi glyph, dark background, correct safe-zone scale.

Small hardening after 1.5.2 (you already shipped 1.5.2 without these).

### Fixed
- **Customization**: third launcher icon **Material 3** (by [BinTianqi](https://github.com/BinTianqi), from [Dhizuku discussion #318](https://github.com/iamr0s/Dhizuku/discussions/318)).
- **Dangerous commands ON**: dish `wipe` + full `api`; API already unrestricted for approved clients.
- **Dangerous commands ON**: dish allows `wipe` and full `api` (including former hard-blocked methods); Dhizuku API already opened all remote_transact. OFF still blocks the dangerous lists.
- **AppIconCache**: correct `getDrawable ?: defaultIcon` parentheses; thread-safe LRU get/put; double-check after decode; try/catch on default and all icon loads.
- **MyDhizukuProvider**: `context ?: error(...)` instead of `context!!`.
- **App management**: turning Allow on clears Block (no more allowApi=true while blocked=true).
- **Logs settings**: level, categories and size are inactive while logging is off; Export and Clear are inactive when the journal is empty; Clear works with logging off if data remains.
- **i18n**: all locales now have the full string set (272 keys); Logs UI localized for de/fr/es/pl/it/pt/pt-BR/ja/zh-CN/zh-TW; other newly filled keys use English until native translation.
- **RequestPermission**: Compose state updated on Main; dialog refuses unknown uid and (API 31+) uid ≠ launcher uid unless the opener is DhizukuF.
- **DaemonService**: package receiver registered before startup cleanup.
- **dish batch**: exit code keeps the highest failure under `--keep-going`.

### Notes
- No protocol change. Rebuild dish dex only if `dish-client/` changed again; otherwise keep the 1.5.2 dex.
- Optional extras for this release are listed in the discussion / RELEASE_NOTES draft — pick what you want before tagging.

## 1.5.2 (10)

Bugfix and dish hardening after 1.5.1. Ships the rebuilt dish client dex and small safety fixes.

### Fixed
- **dish dex** committed in sync with `dish-client/src` (client 1.1 classes in the APK / export).
- Activation **Retry** no longer uses `comp!!` (null-safe).
- dish client: `TransactionTooLargeException` returns a clear error instead of a useless reconnect.
- Dead whitelist branch removed from `MyDhizukuService` (unreachable after the allowApi check).
- Account manager: safer fallback icon when the package icon cannot be loaded.
- **Logs export** holds the store lock for the whole write (no race with append/trim).
- **Customization** launcher switch retries once if the system did not confirm the new entry.
- SharedPreferences flow helper: English comments only.
- **Deactivate**: clears only profile-owner *or* device-owner (not both); refreshes owner state after.
- Activation binder wrapper: clear error if service binder is null (no `!!`).
- **AppIconCache**: thread-safe LRU get/put, safe default icon, try/catch on decode.
- **MyDhizukuProvider**: explicit null check instead of `context!!`.
- App icon cache: safer default drawable fallback.

### dish client (still 1.1 protocol)
- Unchanged protocol. Rebuild with `./dish-client/build.sh` if you edit the client again.
- After install: export dish files again from the Terminal card so terminals pick up the new dex.

## 1.5.1 (9)

Dish client 1.1: clearer structure, stronger handshake across Android versions, and a more complete console CLI.

### Changed (dish client)
- Client sources split into `DishMain`, `DishShell`, `DishConnection`, `DishProtocol` (same protocol 1).
- Handshake: API-aware `IActivityManager` order (WithFeature on API 30+), `activity` / `activity_task`,
  up to 3 attempts with growing timeout, `pingBinder` before use, reconnect after a dead binder.
- CLI: `dish -c ""` exits 0; `dish --help` / `--version` without a connection; `;` chains commands.
- Interactive: `!n`, `reconnect`, `client-version`; history capped at 100; consecutive duplicates skipped.
- Tokenize: bare `;` is a separator; inside double quotes only `"`, `\\`, `$` and backtick are escaped.
- Env: `DISH_DEBUG`, `DISH_CONNECT_ATTEMPTS`, `DISH_CONNECT_TIMEOUT`.
- Docs: `docs/DISH.md` updated for client 1.1.

Rebuild `dish_dhizukuf.dex` with `./dish-client/build.sh` so the APK ships the new client.

## 1.5.0 (8)

New: **Customization** (theme with AMOLED, name and icon, remember for updates, editing of the home screen) and **Logs**.
Closes [#2](https://github.com/AmakerGame/DhizukuF/issues/2) (*change the name and icon of the app, keep them for
updates, AMOLED theme*). This version also carries the fixes of 1.4.1 below.

### Added (Customization)
- **Customization** card on the home screen ([#2](https://github.com/AmakerGame/DhizukuF/issues/2)): *Theme* (System /
  Light / Dark / **AMOLED** with a pure black background, and Dynamic colors), *App name*, *Icon* and *Remember for
  updates*. The package name does not change.
  - **App name**: DhizukuF, Dhizuku, Profile Owner or Device Owner. **Icon**: the **new icon** (default) or the icon of
    the **original Dhizuku** (kept, it cannot be deleted). The two are chosen **independently**: changing one keeps the
    other. Android cannot rename the launcher entry of an installed app, so the manifest has **8 launcher entries** (4
    names x 2 icons, `activity-alias`), each with its own **TV banner**; one is switched on at a time, the new one first,
    so the app always has an entry. The default entry keeps the **old component name**, so icons that earlier versions
    left on the home screen keep working after the update.
  - On a TV the screen shows the **TV banner** of the chosen name and icon. The switch is **verified** (read back from
    the system); a failure is reported, and "Launcher entry in use now" shows what the system has.
  - *Remember the name and icon for updates* (on by default; asked in
    [#2](https://github.com/AmakerGame/DhizukuF/issues/2)): the choice survives updates and is put back at start.
    Off: an update returns them to the defaults.
- **Edit the home screen**: a **pencil** left of the X at the top right switches on editing mode with arrows (order)
  and an eye (hide / show) on every card; any card can be hidden, the pencil always stays; *Reset* restores the default
  order. The order and the hidden cards are kept. Changes show at once and only the newest state is saved.
- Details in [docs/CUSTOMIZATION.md](docs/CUSTOMIZATION.md).

### Fixed (found while testing Customization on a TV)
- A text field took the arrow keys of a remote, so the focus could not leave it (the *Logs* search): **Up and Down now
  move the focus out of a text field**, and *Search* on the keyboard does the same.

### Added
- **Logs.** *Settings > Logs* (off by default) turns on a journal of DhizukuF: service started / stopped, Device Owner
  status, app requested access / connected / disconnected, permission granted / denied / blocked, commands from apps
  (Dhizuku API and dish) with their result, blocked dangerous calls and errors (a crash is written too).
  - A **Logs** card on the home screen, **above Terminal**, shown only while logging is on. The **Logs** screen has
    *Search* (text, app name, package, event type, command, result), newest entries first, and a details view with
    everything that is known (time, type, package, UID, app, command, result, error).
  - Options: *Enable logs*, *Log level* (Errors only / Warnings / Normal / Debug), *Log categories* (service,
    permission, app requests, commands, errors, debug), *Maximum log size* (1 / 5 / 10 / 25 MB, oldest entries are
    deleted), *Export logs* (`dhizukuf-logs-YYYY-MM-DD.txt`), *Clear logs*.
  - Off means off: no file, no thread, no saved event. Commands are recorded by their first words only; see
    [docs/LOGS.md](docs/LOGS.md) for what is and is not recorded.
- The bug report forms ask for the exported journal.

## 1.4.1 (7)

A fix release: one crash, a stale dish file and several small things found in a full review of the project.

### Fixed
- **Crash in Arabic**: the string of the countdown in the permission dialog had `d%` instead of `%d`, so showing the
  dialog threw `UnknownFormatConversionException`. (Inherited from the original project.) All other translations were
  checked with a Java `Formatter` simulation: no more broken format strings.
- Hungarian: the help links of the Shizuku and ADB cards were missing.
- The committed `dish_dhizukuf.dex` was older than `dish-client/src` (no `history`, `!!`, `clear`, the newer error text);
  it is rebuilt from the sources (CI did this already for the APKs; local builds used the old file).
- Sui: `Sui.init()` was called with the package name of the original Dhizuku instead of DhizukuF's own.
- *Account manager*: **Freeze all** switches off every app that signs accounts in (Google Play Services among them) and
  asked nothing; it now asks for confirmation first.
- The "owner" toast of the device admin receiver could throw if the system service was missing.
- dish: inside double quotes a backslash only escapes `"`, `\`, `$` and the backtick, like in a shell. Before, every
  backslash was dropped, so `"C:\path"` became `C:path`.

### Checked
- The command line splitter of dish and the dangerous-call rules of the Dhizuku API were compiled and run with the
  Kotlin compiler against a table of cases (all rules behave as written in SECURITY.md); every Kotlin file of the app
  parses cleanly; all strings of all 40+ translations were checked with a Java `Formatter` simulation, plus the
  Markdown links, the manifest components and the keys of all lazy lists (no duplicates).

## 1.4.0 (6)

### Added
- **Security** screen (new card on the home screen): *Whitelist mode* and *Enable dangerous commands* moved here from
  *Settings*, plus **Require device authentication** with four choices: *Off* (default), *Only on confirmation*,
  *Only when opening the app*, *On confirmation and when opening the app*. The screen lock (PIN, pattern, password),
  fingerprint or face is asked through the system prompt (AndroidX Biometric 1.1.0).
  - *On confirmation*: **Allow** (permission dialog, and switching an app on in *App management*) asks first.
    Refuse, Block, Unblock, switching an app off and doing nothing (timer, Back) never ask. The countdown of the dialog
    waits while the prompt is open.
  - *When opening the app*: DhizukuF is locked until the prompt is passed and again after 30 seconds in the background.
  - The device is checked for a screen lock. Without one (many TV boxes) a message explains it, with a button to the
    Android settings, and the option stays off. Changing the mode asks for the lock too.
- GitHub issue forms made for this project: app / UI, dish terminal, Android TV / D-pad, activation, Hub / API, idea,
  translation (plus a private security link and a pull request template). `.github/create-labels.sh` creates their labels.

### Changed
- **Dangerous commands now really apply to the Dhizuku API.** The Dhizuku library passes only function names such as
  `remote_transact` to DhizukuF, so the old name filter never matched anything. DhizukuF now reads the target interface
  and the transaction code of every `remote_transact` and refuses dangerous methods (see SECURITY.md for the list)
  while the switch is off; `remote_process`, `bind_user_service` and `set_delegated_scopes` are refused as a whole
  (they run code as the owner or hand out its powers). With the switch on everything passes. A client sees a
  `SecurityException` that names the switch. Hub clients are covered the same way.
- Build: Kotlin 2.4.21 and Gradle 9.8.1, like the original Dhizuku.
- *docs/HUB.md* now says what was checked against the source of the Dhizuku client library, and the limit that follows
  from it (see Hub below).

### Fixed
- Dhizuku API: the names of the Binder transactions are read through hidden API; the exemption is now set where it is
  used and an empty answer is not remembered, so the dangerous-call check cannot stay silently off after one early failure.
- Hub: an install of the hub that fails before the commit no longer leaves its install session behind.
- dish `camera` and `screen-capture` (`disable` / `enable`) said `OK` without checking; the value is read back now and a
  refusal of the system is reported as `NOT DONE`.
- The icon cache counted every icon 256 times too big, so it held about one icon and the lists reloaded icons while
  scrolling. It counts in KB now.
- Pressing *Cancel* while an activation was already inside a system call could show the result of the cancelled
  activation afterwards.
- A dish terminal whose package cannot be resolved can be switched on / blocked in *App management* (it did nothing).
- The Shizuku account log (`log.txt`) was never trimmed; it stops at 256 KB now.

## 1.3.0 (5)

### Changed
- **Remote / D-pad**: every button now shows the focus frame (app bar buttons, owner-type menu, block / unblock,
  Freeze, Terminal and the other dialogs buttons) - before, only some of them did. The permission dialog starts with the
  focus on **Refuse** on a TV or a box without a touch screen, so a key that is still held down from the previous screen
  cannot grant access by accident. New helpers in `TvFocus.kt`: `TvButton`, `TvOutlinedButton`, `TvIconButton`.
- **Activation screen with a remote**: the D-pad jumped from the back arrow straight to **OK** and never reached the
  list of apps, and once the focus was on "back" or "OK" nothing could be selected. On a TV or a box without a touch
  screen the screen is now ONE list: the apps, then the **OK** button (and the owner-type menu in Shizuku mode) as its
  last item; the back arrow is not a D-pad target there (the remote's Back key does the same). The rows are plain
  clickable rows (like the other lists), point at each other explicitly, the first app gets the focus at start, and the
  status dialog starts with the focus on its first button. The same row style is used in *App management* and for the
  switch rows in *Settings* (`tvToggle` in `TvFocus.kt`).
- A refusal of the permission dialog by any way (Back, timeout, losing focus) now reaches a waiting dish terminal at
  once instead of after its timeout.

### Fixed
- Settings and the dish registry now live in device protected storage (existing values are moved over). Before, a
  call during Direct Boot (provider / boot receiver / daemon service) threw `IllegalStateException`.
- Permission dialog: the answer is saved and sent to the client exactly once (it used to run on every `finish()`);
  a request replaced by a new one is answered `DENIED` instead of hanging; a dead client no longer crashes the app;
  no `finish()` from composition or from a background thread; rotation no longer denies the request.
- Daemon service: calls `startForeground()` before stopping (no `ForegroundServiceDidNotStart` crash); a background
  error no longer crashes the app; an unreadable signature no longer deletes (and so un-blocks) an entry.
- dish: `api` was treated as harmless if `--list` / `--sig` appeared anywhere in the line; only leading options count now.
  The in-memory log keeps fewer words of `batch` / `api` so values are not stored.
- Signature check uses all signers of an app (identical value for single-signer apps), `getPackagesForUid` no longer
  throws on an empty list.

## 1.2.0 (4)

### Added
- **Dhizuku Compatibility Hub**: a hidden plugin (`com.rosan.dhizuku`, no launcher icon) that forwards the Dhizuku API to
  DhizukuF, so apps written for the original Dhizuku work with DhizukuF. New module `:hub`, built with the app, signed with
  the same key and with the same version (it reads `version.properties`); the APK is carried in the app and installed
  silently from *Settings > Dhizuku Compatibility Hub*, the first card, with install / update / remove and a status line.
  When the original Dhizuku blocks it the card offers **Replace**, with a confirmation naming the app that will be
  removed. See [docs/HUB.md](docs/HUB.md). The idea of the hub is by @Jozinho-netizen. The release workflow also attaches `DhizukuF-Hub-<tag>.apk`.
- New dish commands: `log` (audit log), `batch`, `uninstall`, `app-restrictions`, `lock-task`, `vpn`, `location`,
  `backup`, `time`, `lock-timeout`, `adb-wifi`, `ime`, `bugreport`, and `help -s WORD`. Dangerous forms (`uninstall`,
  `lock-task set|clear`, `vpn on`, `time set`, `ime allow|reset`, `adb-wifi enable`) need *Enable dangerous commands*.
- dish stability: a command is stopped after 40 s instead of blocking a Binder thread; internal failures are reported
  as `NOT DONE`.
- dish client (source): every `IActivityManager` broadcast variant is tried until one works, the handshake is sent
  twice (DhizukuF may need to start first), one automatic reconnect after a dead binder, error messages include the
  Android API level, and the console has `history`, `!!` and `clear`.
- New workflow **Rebuild dish dex**: when `dish-client/` changes on a branch (never on a tag) it rebuilds the dex with d8,
  verifies it and commits it back to that branch, so the repository always holds a dex that matches the source.
- `dish-client/build.sh` supports d8 (Android SDK build-tools) as well as dx and verifies the dex with the new
  `dish-client/verify_dex.py`; both workflows rebuild the dex before the APK and keep the committed one if that fails.

### Fixed
- App management: switching a dish terminal **off** removes it from the list (the next dish request registers it
  again). A terminal that was refused, not answered in time, or whose app was uninstalled no longer stays behind as a
  disabled row either; blocked terminals keep their entry so the block is not lost.
- Compatibility: the `android.software.device_admin` feature is no longer *required*, so the app installs on TV
  boxes that do not declare it (without a device policy service it shows that it is not activated).
- The `dish` launcher now finds `app_process` on images that only ship a 32/64-bit variant, resolves its own folder,
  uses `getprop` by full path, and on Android 14+ explains how to place the files when the `.dex` cannot be made
  read-only (shared storage).

## 1.1.0 (3)

### Added
- **Android TV support**: appears in the TV launcher with a banner, no touch screen required, full D-pad /
  remote navigation (every card and switch row is focusable and shows a focus frame; a settings row is toggled
  with the centre button). If the device has no folder picker, *Export dish files* saves to the app folder
  (`Android/data/com.EdS.DhizukuF/files/dish`) and shows the path.
- Tapping the **Terminal (dish)** card opens a short "How to use dish" dialog: dish is not a terminal
  inside the app, export the files, run dish in a terminal app (best in Termux), and the three steps.
  It has an *Export dish files* button.

### Changed
- Texts that mean this app now say **DhizukuF** (enable switch, permission dialog, settings, block texts,
  notification) in every language; texts that mean other Dhizuku implementations or the Dhizuku API keep "Dhizuku".
- The activation card is titled **Activation by DhizukuF** (was "Dhizuku") in every language. Its description
  still says "Dhizuku", because it refers to other Dhizuku implementations.
- Device Owner vs Profile Owner: `status` shows the mode; commands that need the Device Owner answer
  `NOT DONE: ... needs Device Owner, but DhizukuF is Profile Owner`; `help` marks them with `*`
  and `help COMMAND` has a `Needs:` line. `SecurityException` answers mention the mode.

### Translations
- All missing strings are now translated into every language of the app, including the dish
  texts, user and account management and error messages (except Manchu `mnc`, which stays in
  English where no translation exists). Hausa (`ha`) was empty and is now fully translated.
  These translations were prepared without native review; corrections are welcome.

### Security
- Least privilege: removed the unused `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` permissions and the
  unused FileProvider (its paths covered the whole external storage); `DaemonReceiver` is no longer exported.
- New switch **Enable dangerous commands** (off by default) for dish and the regular Dhizuku API; see
  [docs/DISH.md](docs/DISH.md#dangerous-commands). For the regular API it is best effort.
- Fixed: a **blocked** app (or a pending request) was deleted from the database every time the daemon
  service started or a package changed, which silently un-blocked it. Only a missing package or a changed
  signature removes an entry now, and an app update no longer drops its approval.
- Fixed: the caller's signature was cached in the Dhizuku service, so an app updated with a different
  certificate could keep access until the service was recreated. It is checked on every call now.
- `allowBackup` is now off: the approval database cannot be backed up or restored onto another device.
- The dish handshake receiver ignores malformed extras (they could crash the app) and limits parallel
  handshakes.
- Unapproved callers can no longer block Binder threads for 60 s (max 4 waiting requests, one per app),
  and the approval dialog is shown at most once per 10 seconds per app.
- dish command lines are size-limited and internal error details are no longer returned to callers.
- `dish api` also blocks `removeUser*` calls and `clearApplicationUserData` outside dpm; dish refuses to
  hide, suspend or clear the data of DhizukuF itself.
- New [SECURITY.md](SECURITY.md) with the protection model and how to report vulnerabilities.

### Fixed
- Android TV / D-pad: on **Activation by DhizukuF** (and by Shizuku) the apps in the list could not be chosen, only
  Back and OK were reachable. Each row is now one focus target with a focus frame; OK also has a frame. On a TV the first app is focused automatically when the list opens.
- Android TV / D-pad: buttons placed inside a card (**Export dish files**, **View command**, the delete button of a
  user, the checkbox when choosing an admin) could not be reached with the remote, because the card itself took
  the focus. Cards that only hold buttons are no longer focus targets, cards with an action and buttons skip the
  D-pad but keep touch, and all text buttons and the approval dialog buttons show a focus frame. The dish card has a
  *How to use dish* button for the remote.
- Opening a link no longer crashes on devices without a browser (the link is copied instead).
- The **Terminal (dish)** card was shown only when DhizukuF was already an owner, so on a device that
  was not (yet) an owner, or had not refreshed its state, it looked missing. It is now always shown.
  Without an owner it explains that dish will refuse commands; in Profile Owner mode it notes that
  commands needing the Device Owner are unavailable.

## 1.0.0 (1)

### Added
- **Enable dish** switch in Settings, next to **Enable Dhizuku**. dish no longer depends on the
  Dhizuku switch, and the Dhizuku switch no longer affects dish.
- dish checks access **before** the console opens: the `dish` launcher runs a silent `ping` first.
  If dish is off, DhizukuF is not the Device Owner, or access is refused, no prompt appears.
- When dish is off, a terminal is neither registered in *App management* nor shown an approval window.
- New prompt: `dish$ ` instead of `dish> `.
- New commands: `version`, `id`, `device`, `ping`, `list`, `app-info`, `is-suspended`,
  `enable-system-app`, `install-existing`, `clear-data`, `permission-policy`, `keyguard`,
  `status-bar`, `mute`, `adb`, `stay-awake`, `auto-time`, `auto-timezone`, `private-dns`,
  `owner-info`, `org-name`, `restriction has|available`, `settings list`.
- **`dish api`** (alias `call`): direct calls to any public method by name, typed arguments
  (`s: i: l: f: d: b: cn: strs: ints: null @admin`), `--list`, `--sig`, `--no-admin` and
  `--on dpm|pm|um|am|audio|power|wifi|conn|notif|tele`.
- `help` prints only the command names; `help COMMAND` shows description, usage and an example.
- Unknown commands get suggestions.

### Changed
- Every dish answer says what happened: `OK: ...`, `NOT DONE: ...` (exit code 1) or `Usage: ...`
  (exit code 2). Changes to restrictions, settings and ADB are verified by reading the value back.
- `suspend` / `unsuspend` report which packages succeeded and which did not.
- Clearer access-check messages (`Access check failed: ...`) with the next step to take.
- `status` shows owner state, admin component and Android version in labelled lines.

### Fixed
- User management: the account manager label took most of the card width, so a user name such as
  "Адріан" was wrapped letter by letter. The label now sits under the user ID.

### Notes
- `dish_dhizukuf.dex` was changed in place (the prompt string and the sorted string table) because
  no dex compiler was available. `dish-client/src` contains the matching source change; a rebuild
  with `dish-client/build.sh` gives the same behaviour.
- Existing users must export the dish files again to get the new launcher and client.

## Earlier fork changes

### Added
- **dish terminal**: `Terminal (dish)` card with *Export dish files*, a Binder-based client
  (`DishMain`), and the server side (`DishReceiver`, `DishBinder`, `DishEngine`).
- Terminals are registered in *App management* as `<app> (dish)` and use the normal approval dialog.
- Settings: **Show dish** label and **Advanced confirmation window** (Block / Allow / Don't allow).
- Basic commands: `status`, `lock`, `reboot`, `hide`, `suspend`, `block-uninstall`, `permission`,
  `restriction`, `camera`, `screen-capture`, `settings`, `timezone`, `call`.
- Application ID `com.EdS.DhizukuF`.
