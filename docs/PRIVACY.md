# Privacy Policy

DhizukuF keeps its settings and access decisions on the device. It does not require an account. Optional logs are stored locally and are shared only if you export them.

## Information stored on the device

- **Settings:** your DhizukuF options, including security, appearance and log settings.
- **Access decisions:** the UID and signing-certificate fingerprint for apps that request Dhizuku access, plus whether each app is allowed or blocked. These records let DhizukuF check the caller on every API request.
- **Optional journal:** *Settings > Logs* is off by default. When enabled, it can record app names, package names and UIDs, permission decisions, command names, results, and DhizukuF errors. Command arguments and normal command output are not recorded; a system error may include details about the failed call. The journal stays in DhizukuF's private storage and has a configurable size limit.
- **dish command history:** the last 200 command summaries are kept in memory while DhizukuF is running. Only the first words of each command are kept.

An exported journal also includes the DhizukuF version, Android version and device model. Review the file before sharing it in a public issue or with another person. You can clear the journal in *Settings > Logs*; uninstalling DhizukuF removes its private app data.

## Sharing and third-party software

DhizukuF does not send the journal automatically. Exporting it is a user action through Android's file or share interface. DhizukuF can use the Shizuku API as an optional local activation method; this is not an analytics or account service.

## Contact

For privacy questions, open an issue in the [DhizukuF repository](https://github.com/AmakerGame/DhizukuF/issues).
