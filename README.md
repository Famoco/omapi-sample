# Famoco OMAPI Sample

[![Build](https://github.com/famoco/omapi-sample/actions/workflows/build.yml/badge.svg)](https://github.com/famoco/omapi-sample/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

Sample Android application showing how to talk to a **Secure Element** (embedded SE, SIM card,
SAM…) from an Android app with the **Open Mobile API** (OMAPI),
[`android.se.omapi`](https://developer.android.com/reference/android/se/omapi/package-summary).

It is provided by [Famoco](https://www.famoco.com) to help integrators build applications for
Famoco Android devices, but it only uses the public Android SDK and runs on any device that
provides an OMAPI service.

<p>
  <img src="docs/images/screenshot.png" alt="Service, app identity and readers" width="320">
  <img src="docs/images/screenshot-exchange.png" alt="SAM AV2 Get Random exchange" width="320">
</p>

## Contents

- [What the sample shows](#what-the-sample-shows)
- [Requirements](#requirements)
- [Build and run](#build-and-run)
- [Using the app](#using-the-app)
- [Project structure](#project-structure)
- [Using OMAPI in your own app](#using-omapi-in-your-own-app)
- [Access control](#access-control)
- [Troubleshooting](#troubleshooting)
- [Tested devices](#tested-devices)
- [License](#license)
- [References](#references)

## What the sample shows

- Connecting to the OMAPI system service (`SEService`) and handling the case where it is missing.
- Listing the Secure Element readers, checking that an SE is present and reading its ATR.
- Opening a **logical** or **basic** channel to an applet selected by its AID, or a basic
  channel without AID to talk to a SAM.
- Sending command APDUs and decoding the responses and status words.
- Releasing sessions and channels reliably, and running OMAPI calls off the main thread.
- Turning OMAPI exceptions into a diagnosis (access denied, applet not found…).
- Displaying the app signing certificate hashes that the SE access rules must contain.

## Requirements

| Item          | Requirement                                                                     |
|---------------|---------------------------------------------------------------------------------|
| Android       | 9 (API 28) or later: `android.se.omapi` was introduced in Android 9             |
| Device        | An OMAPI service (`SecureElementService`) and at least one Secure Element       |
| Access rights | An access rule on the SE that allows this app, see [Access control](#access-control) |
| Build         | JDK 17 or later, Android SDK platform 37                                        |

No Android permission is needed: OMAPI access is controlled by the Secure Element itself.

## Build and run

```bash
git clone https://github.com/famoco/omapi-sample.git
cd omapi-sample
./gradlew installDebug
```

Or open the project in Android Studio and run the `app` configuration.

Other useful tasks:

```bash
./gradlew testDebugUnitTest   # unit tests (APDU encoding, hex, status words)
./gradlew lintDebug           # Android lint
./gradlew assembleRelease     # minified release APK, signed with the debug key
```

> The release build is signed with the debug key so that it builds out of the box. Use your own
> signing configuration for production, and remember that **access rules are bound to the
> signing certificate**: an app signed with another key is a different app for the SE.

## Using the app

1. **OMAPI service**: shows whether the service is connected and its OMAPI version, and the
   `android.hardware.se.omapi.*` features declared by the device (Android 11 and later).
2. **App identity**: the package name and the SHA-1 / SHA-256 hashes of the signing certificate.
   Give these values to whoever manages the access rules of your Secure Element.
3. **Readers**: the readers exposed by the device. Select the one to use.
4. **Channel and APDUs**:
   - choose a preset or enter the AID of your applet, and the P2 of the SELECT command
     (usually `00`);
   - choose **Logical** (recommended for applets on an eSE or a SIM card) or **Basic** (for SAMs
     and cards without logical channels). Presets set this for you;
   - enter one command APDU per line, in hexadecimal. Lines starting with `#` are comments;
   - tap **Open channel and send**. The app opens the channel (which selects the applet), sends
     each APDU in order, then closes the channel.
5. **Log**: the SELECT response, every command (`>>`) and response (`<<`) with its status word,
   and the errors. Text can be selected and copied.

Presets:

| Preset          | AID                            | APDU         | Description                                         |
|-----------------|--------------------------------|--------------|-----------------------------------------------------|
| ISD: GET CPLC   | `A000000151000000`             | `80CA9F7F00` | Reads the Card Production Life Cycle data from the GlobalPlatform Issuer Security Domain |
| Payment: PPSE   | `325041592E5359532E4444463031` | (none)       | Selects the contactless payment directory (`2PAY.SYS.DDF01`) |
| SAM AV2: Get Random | (none), basic channel      | `8084000008` | NXP MIFARE SAM `SAM_GetRandom`: returns 8 random bytes (Le). Select the SAM reader first |

Whether these succeed depends on the applets installed on your SE and on its access rules. For
instance, PPSE only succeeds if a payment applet is installed.

### Talking to a SAM

Famoco devices with a SAM slot expose it as an extra reader, for instance `AT901` or `AK95641`
depending on the model. A SAM (Secure Access Module) such as the NXP MIFARE SAM AV2 is not a
GlobalPlatform card: it has no applet to select and does not support logical channels. Use the
**basic channel without AID**:

```kotlin
val random = client.withChannel(
    readerName = "AT901",          // SAM reader name: depends on the device
    aid = null,
    channelType = ChannelType.BASIC,
) { channel ->
    channel.transmit(CommandApdu(0x80, 0x84, 0x00, 0x00, ne = 8)) // SAM_GetRandom
}
```

Opening a logical channel on a SAM fails with `UnsupportedOperationException`.

Some Java Card SAMs do not support logical channels either. Use the **basic channel with the
applet's AID**: `openBasicChannel(aid)` sends the SELECT for you, then send the applet's commands
as usual. In the demo app, pick a preset or **Custom**, then select **Basic**.

```kotlin
val cplc = client.withChannel(
    readerName = "AT901",
    aid = Hex.decode("A000000151000000"), // the applet to select, here the ISD
    channelType = ChannelType.BASIC,
) { channel ->
    channel.transmit(CommandApdu.getData(0x9F7F)) // GET DATA CPLC
}
```

The basic channel is shared: only one application at a time can hold it, so close it quickly
(`withChannel` does this for you).

## Project structure

```
app/src/main/java/com/famoco/omapisample/
├── omapi/                      Reusable OMAPI layer: copy this package into your app
│   ├── SecureElementClient.kt  Connection, readers, channel lifecycle (coroutines)
│   ├── CommandApdu.kt          ISO 7816-4 command APDU builder (short and extended)
│   ├── ResponseApdu.kt         Response APDU parsing and status word descriptions
│   ├── OmapiErrors.kt          Exceptions and diagnosis of OMAPI errors
│   └── Hex.kt                  Hexadecimal encoding and decoding
├── util/DeviceInfo.kt          Declared SE features and signing certificate hashes
└── ui/                         Demo screen (Jetpack Compose + ViewModel)
    └── theme/                  Theme and UI components
```

The `omapi` package has no dependency other than the Android framework and
`kotlinx-coroutines`; the UI only shows how to use it.

## Using OMAPI in your own app

### With the sample's `SecureElementClient`

```kotlin
val client = SecureElementClient(context)

// In a coroutine (e.g. viewModelScope.launch): the calls run on Dispatchers.IO.
try {
    val response = client.withChannel(
        readerName = "eSE1",
        aid = Hex.decode("A000000151000000"),
    ) { channel ->
        channel.transmit(CommandApdu.getData(0x9F7F))
    }
    if (response.isSuccess) {
        Log.i(TAG, "CPLC: ${response.data.toHex()}")
    }
} catch (e: Exception) {
    Log.e(TAG, describeOmapiError(e), e)
}

// When done, e.g. in ViewModel.onCleared():
client.close()
```

### With the raw `android.se.omapi` API

The essential sequence, without the wrapper:

```kotlin
// The listener runs on this executor, off the main thread: OMAPI calls are blocking IPC.
val executor = Executors.newSingleThreadExecutor()
lateinit var seService: SEService

fun exchange() {
    // 2. Pick a reader.
    val reader = seService.readers.first { it.name.startsWith("eSE") }
    if (!reader.isSecureElementPresent) return

    // 3. Open a session, then a logical channel: this selects the applet.
    val session = reader.openSession()
    try {
        val channel = session.openLogicalChannel(aid, 0x00) ?: error("No channel available")
        try {
            val selectResponse = channel.selectResponse
            // 4. Exchange APDUs. The response ends with the status word (90 00 on success).
            val command = byteArrayOf(0x80.toByte(), 0xCA.toByte(), 0x9F.toByte(), 0x7F, 0x00)
            val response = channel.transmit(command)
        } finally {
            channel.close()
        }
    } finally {
        session.close()
    }
}

// 1. Connect. The listener is called once the service is bound.
seService = SEService(context, executor) { exchange() }

// 5. Disconnect when the SE is no longer needed.
seService.shutdown()
```

### Best practices

- **Never call OMAPI on the main thread.** Every call is a blocking Binder IPC, and an APDU
  exchange can take hundreds of milliseconds.
- **Always close channels and sessions**, in `finally` blocks. An SE supports only a few logical
  channels at the same time (often 3 or 4), shared by every app on the device.
- **Prefer logical channels** for applets on an eSE or a SIM card. The basic channel (channel 0)
  is shared by the whole device and is often not available to apps on these SEs. SAMs, and some
  Java Card SAMs, only work with the basic channel: see [Talking to a SAM](#talking-to-a-sam).
- **Do not hold channels open** between user actions: open, exchange, close.
- **Select applets with `openLogicalChannel(aid)`**, not with a SELECT APDU: the OMAPI service
  rejects `SELECT by DF name` and `MANAGE CHANNEL` commands sent with `transmit()`, and it
  manages the channel number in the CLA byte.
- **Do not hard-code reader names.** Names follow the pattern `eSE<n>`, `SIM<n>` and `SD<n>`,
  but the list depends on the device, and Famoco devices also expose SAM readers (`AT901`,
  `AK95641`…). Use `SEService.getReaders()` and `Reader.isSecureElementPresent()`.
- **Handle a missing service.** The `SEService` callback never fires on a device without an
  OMAPI service: use a timeout, as `SecureElementClient.connect()` does.
- **Declare the SE features** your app needs in the manifest
  (`android.hardware.se.omapi.ese`, `.uicc`, `.sd`) with `required="true"` if it cannot work
  without them. Devices declare these features from Android 11.

## Access control

Android does not let any app talk to any applet: the OMAPI service enforces the
**GlobalPlatform Secure Element Access Control** rules stored on the SE (ARA-M applet or ARF
file system). A rule associates an applet AID with the **hash of an app signing certificate**
(and optionally a package name).

If the rules do not allow your app, opening the channel fails with a `SecurityException`.

The complete guide, including how to get the certificate hash of your app, is in
[docs/ACCESS_CONTROL.md](docs/ACCESS_CONTROL.md).

## Troubleshooting

| Symptom in the log                                   | Exception                          | Likely cause and fix |
|------------------------------------------------------|------------------------------------|----------------------|
| "The OMAPI service did not respond"                  | `OmapiUnavailableException`        | The device has no OMAPI service, or it is disabled. Check `adb shell dumpsys secure_element`. |
| Reader listed with "No SE"                           | —                                  | No card inserted in this slot (SIM, SAM), or the SE is not powered. |
| "Access denied by the Secure Element access control" | `SecurityException`                | No access rule for this AID and this certificate. See [docs/ACCESS_CONTROL.md](docs/ACCESS_CONTROL.md). Remember that debug and release builds have different certificates. |
| "Applet not found"                                   | `NoSuchElementException`           | Wrong AID, or the applet is not installed on this SE. |
| "No logical channel available"                       | `ChannelUnavailableException`      | All logical channels are in use: another app or your own code did not close its channels. |
| "Operation not supported"                            | `UnsupportedOperationException`    | The SE does not support logical channels, or this P2 value. Try P2 `00`, or the basic channel. |
| "Invalid argument"                                   | `IllegalArgumentException`         | The APDU is malformed, or is a SELECT by DF name / MANAGE CHANNEL sent with `transmit()`. |
| "Communication error"                                | `IOException`                      | The SE was removed or an I/O error occurred. On some devices, also returned when the applet is not installed. Retry; check the AID; check `adb logcat`. |
| "Communication error" on a SAM reader shown as "SE present" | `IOException`              | Some SAM readers report a SAM as present even when the card cannot be powered. Reseat the SAM. If the SAM is a Java Card SAM, use the basic channel with the applet's AID. |
| SW `6982` / `6985` in a response                     | —                                  | The applet itself refused the command (authentication, state…). Not an OMAPI problem. |

Useful commands:

```bash
adb logcat -s SecureElementClient OMAPI.SEService SecureElementService
adb shell dumpsys secure_element
```

## Tested devices

| Device         | Android | Readers                        | Verified                                                         |
|----------------|---------|--------------------------------|------------------------------------------------------------------|
| Famoco FX808   | 10      | `eSE1`, `SIM1`, `AT901`        | CPLC and PPSE on `eSE1`; Get Random on the SAM in `AT901`        |
| Famoco FX808,2 | 15      | `eSE1`, `AK95641`              | CPLC on `eSE1`; Get Random on the SAM in `AK95641`               |
| Famoco FX107   | 12      | `eSE1`, `AT901`                | CPLC on `eSE1`; Java Card SAM in `AT901` over the basic channel  |
| Famoco FP200   | 10      | `eSE1`, `SIM1`, `SIM2`         | CPLC and PPSE on `eSE1`                                          |
| Famoco FP206   | 12      | `eSE1`, `AT901`, `AK95641`     | CPLC on `eSE1`; Get Random on the SAM in `AT901`                 |

All devices run OMAPI 3.3. The screenshots were taken on an FP206.

## License

Copyright 2026 Famoco. The source code is licensed under the
[Apache License, Version 2.0](LICENSE).

The Famoco name and logos are trademarks of Famoco and are not covered by this license. The
Montserrat font files are licensed under the [SIL Open Font License 1.1](third_party/montserrat/OFL.txt).

## References

- [`android.se.omapi` package reference](https://developer.android.com/reference/android/se/omapi/package-summary)
- [GlobalPlatform Open Mobile API specification](https://globalplatform.org/specs-library/)
- [GlobalPlatform Secure Element Access Control specification](https://globalplatform.org/specs-library/)
- [Android CTS: Secure Element tests and test access rules](https://source.android.com/docs/compatibility/cts/secure-element)
