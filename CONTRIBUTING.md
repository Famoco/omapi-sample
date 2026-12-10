# Contributing

Thank you for your interest in this sample.

## Reporting issues

Please open a GitHub issue with:

- the device model and Android version,
- the reader used (`eSE1`, `SIM1`, `AT901`…), the channel type (logical or basic) and the AID,
- the content of the app log (you can select and copy it), and the relevant `adb logcat` lines
  (`adb logcat -s SecureElementClient OMAPI.SEService SecureElementService`).

Do not post secret keys, PINs or personal data from your Secure Element.

## Pull requests

1. Keep the sample small and focused on OMAPI: it is meant to be read and copied.
2. Document public classes and functions with KDoc.
3. Check that the build, unit tests and lint pass:

   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleDebug
   ```

4. Add an entry to [CHANGELOG.md](CHANGELOG.md).

By contributing, you agree that your contributions are licensed under the
[Apache License 2.0](LICENSE).
