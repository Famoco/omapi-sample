# Changelog

All notable changes to this project are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project
uses [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-12-10

### Added

- `SecureElementClient`: coroutine wrapper around `android.se.omapi` (connection with timeout,
  reader listing with ATR, channel lifecycle management, logical or basic channel).
- `CommandApdu` / `ResponseApdu` / `StatusWords`: ISO/IEC 7816-4 APDU helpers, short and
  extended length.
- `describeOmapiError`: diagnosis of the exceptions raised by OMAPI, including devices that
  report a missing applet as an I/O error.
- Demo screen with the Famoco look: reader selection, logical or basic channel, APDU scripts,
  exchange log, and display of the app signing certificate hashes needed for access rules.
- Presets: GET CPLC on the GlobalPlatform ISD, PPSE selection, and `SAM_GetRandom` on an NXP
  MIFARE SAM over the basic channel without AID.
- Documentation: README (usage, talking to a SAM, best practices, troubleshooting, tested
  devices), access control guide.
- Tested on Famoco FX808, FX808,2, FX107, FP200 and FP206.
