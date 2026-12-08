package com.yasinkacmaz.jetflix.util

import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

actual class PlatformInfoProvider(private val buildType: BuildType) {
    actual val platformInfo: PlatformInfo = PlatformInfo(
        appVersionName = appVersionName(),
        languageCode = languageCode(),
    )

    private fun languageCode(): String =
        NSLocale.preferredLanguages.firstOrNull()?.toString()?.substringBefore("-") ?: "en"

    private fun appVersionName(): String {
        val bundle =
            (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String) ?: "Unknown"
        return "$bundle${buildType.versionSuffix}"
    }
}
