package com.yasinkacmaz.jetflix.util

import kotlinx.browser.window

actual class PlatformInfoProvider(private val buildType: BuildType) {
    actual val platformInfo: PlatformInfo = PlatformInfo(
        appVersionName = "${WasmVersionInfo.VERSION_NAME}${buildType.versionSuffix}",
        languageCode = window.navigator.language.substringBefore("-"),
    )
}
