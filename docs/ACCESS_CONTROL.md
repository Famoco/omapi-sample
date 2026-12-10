# Secure Element access control

This guide explains why an app may be refused access to an applet through OMAPI, and what is
needed to grant it.

## How it works

Android does not use permissions to protect Secure Elements. Instead, the OMAPI service
(`SecureElementService`) implements the **GlobalPlatform Secure Element Access Control (SEAC)**
specification: before opening a channel to an applet, it reads the access rules **stored on the
Secure Element itself** and checks whether they allow the calling app. The check applies to
logical channels and to the basic channel alike.

```
App ──openLogicalChannel(AID)──► OMAPI service ──reads rules──► ARA-M applet or ARF (on the SE)
                                      │
                                      └── rule matches the AID and the app's certificate hash?
                                             yes → channel opened
                                             no  → SecurityException
```

A rule associates:

| Field                     | Content                                                                        |
|---------------------------|--------------------------------------------------------------------------------|
| Target                    | One applet AID, or all applets of the SE                                       |
| Device application        | The **hash of the app signing certificate**, optionally with the package name, or all apps |
| Permissions               | Access allowed or denied, optionally an APDU filter, and NFC event access      |

The rules can be stored in two places:

- **ARA-M** (Access Rule Application Master): an applet on the SE, with AID
  `A00000015141434C00`. This is the usual solution on embedded SEs and on recent SIM cards.
- **ARF** (Access Rule Files): a PKCS#15 file structure, mostly found on older SIM cards.

On SIM cards, these rules also grant Android *carrier privileges*.

### When the SE has no rules

The behavior when an SE holds neither an ARA-M nor an ARF depends on the SE type: in the AOSP
implementation, access to a UICC is then denied to all apps, whereas access to an embedded SE
is granted. Device makers can change this behavior, so do not rely on it: ask for an explicit
rule.

## What you need to provide

The organization that manages the Secure Element (SE issuer, SIM card operator, or device
manufacturer for an embedded SE, depending on your project) needs:

1. **The AID(s)** of the applet(s) your app must access.
2. **The hash of your app signing certificate**: SHA-1 is supported by every version of the
   specification; SHA-256 is accepted by recent ARA-M applets and Android versions.
3. Optionally **the package name** of your app, to restrict the rule to it.

> **Debug and release builds are signed with different keys**, so they have different
> certificate hashes. Ask for a rule for each certificate you use (for instance your debug key
> during development and your release key in production). If you publish on Google Play with
> Play App Signing, the certificate to declare is the **app signing key** managed by Google,
> shown in the Play Console, not your upload key.

## Getting the certificate hash

### From the sample app

The **App identity** card of the sample shows the package name and the SHA-1 and SHA-256 hashes
of the certificate the running app is signed with. The code is in
[`DeviceInfo.kt`](../app/src/main/java/com/famoco/omapisample/util/DeviceInfo.kt); you can reuse
it in your own app to display or log this information.

### From an APK

```bash
apksigner verify --print-certs app-release.apk
```

`apksigner` is in the `build-tools` folder of the Android SDK. Use the
`certificate SHA-1 digest` or `certificate SHA-256 digest` line.

### From a keystore

```bash
keytool -list -v -keystore my-release-key.jks -alias my-alias
```

For the default debug keystore:

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
```

### With Gradle

```bash
./gradlew signingReport
```

## Checking access

1. Install the app signed with the certificate declared in the rule.
2. Select the reader, enter the AID and tap **Open channel and send**.
3. If the log shows *Access denied by the Secure Element access control*, the rule does not
   match. Check, in this order:
   - the AID, byte for byte;
   - the certificate hash: debug or release build, Play App Signing;
   - the package name, if the rule contains one;
   - that the access rules have been reloaded: the OMAPI service may cache them, and rebooting
     the device forces a reload.
4. `adb logcat -s SecureElementService` usually explains why the access was refused.

## Further reading

- GlobalPlatform Device Technology, *Secure Element Access Control* specification
  ([GlobalPlatform specifications library](https://globalplatform.org/specs-library/))
- [Android CTS: Secure Element tests](https://source.android.com/docs/compatibility/cts/secure-element),
  which describe the test access rules used to validate devices
