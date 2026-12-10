/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.famoco.omapisample.omapi.toHex
import java.security.MessageDigest

/**
 * Information needed to diagnose OMAPI access on a device.
 *
 * @property packageName this app's package name
 * @property certificateSha1 SHA-1 of the app signing certificate(s), as used in access rules
 * @property certificateSha256 SHA-256 of the app signing certificate(s)
 * @property hasEseFeature the device declares `android.hardware.se.omapi.ese`
 * @property hasUiccFeature the device declares `android.hardware.se.omapi.uicc`
 * @property hasSdFeature the device declares `android.hardware.se.omapi.sd`
 *
 * The three features are `null` before Android 11 (API 30), where they do not exist: OMAPI
 * readers are then only discoverable through [android.se.omapi.SEService.getReaders].
 */
data class DeviceInfo(
    val packageName: String,
    val certificateSha1: List<String>,
    val certificateSha256: List<String>,
    val hasEseFeature: Boolean?,
    val hasUiccFeature: Boolean?,
    val hasSdFeature: Boolean?,
) {
    companion object {
        /**
         * Reads the information for the app running in [context].
         *
         * The `FEATURE_SE_OMAPI_*` constants are only queried on Android 11+ (inlined strings).
         */
        @SuppressLint("InlinedApi")
        fun read(context: Context): DeviceInfo {
            val pm = context.packageManager
            val certificates = signingCertificates(context)
            val hasFeatures = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            fun feature(name: String): Boolean? = if (hasFeatures) pm.hasSystemFeature(name) else null
            return DeviceInfo(
                packageName = context.packageName,
                certificateSha1 = certificates.map { digest("SHA-1", it) },
                certificateSha256 = certificates.map { digest("SHA-256", it) },
                hasEseFeature = feature(PackageManager.FEATURE_SE_OMAPI_ESE),
                hasUiccFeature = feature(PackageManager.FEATURE_SE_OMAPI_UICC),
                hasSdFeature = feature(PackageManager.FEATURE_SE_OMAPI_SD),
            )
        }

        /**
         * Returns the DER-encoded certificate(s) the app is signed with. Access rules stored on the
         * Secure Element are matched against the hash of these certificates.
         */
        private fun signingCertificates(context: Context): List<ByteArray> {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            }
            val signingInfo = info.signingInfo ?: return emptyList()
            // The certificate(s) the APK is currently signed with (key rotation history excluded).
            return signingInfo.apkContentsSigners.orEmpty().map { it.toByteArray() }
        }

        private fun digest(algorithm: String, bytes: ByteArray): String =
            MessageDigest.getInstance(algorithm).digest(bytes).toHex(":")
    }
}
