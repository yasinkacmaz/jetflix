package com.yasinkacmaz.jetflix.util

import java.util.Locale

actual class PlatformInfoProvider(private val buildType: BuildType) {
    actual val platformInfo: PlatformInfo = PlatformInfo(
        appVersionName = "${System.getProperty("jpackage.app-version") ?: "Unknown"}${buildType.versionSuffix}",
        languageCode = Locale.getDefault().language,
    )
}
