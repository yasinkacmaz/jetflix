package com.yasinkacmaz.jetflix.util

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import java.util.Locale

actual class PlatformInfoProvider(private val context: Context, private val buildType: BuildType) {
    actual val platformInfo: PlatformInfo = PlatformInfo(
        appVersionName = appVersionName(context),
        languageCode = locale(context).language,
    )

    private fun locale(context: Context): Locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.getSystemService(LocaleManager::class.java).applicationLocales.get(0) ?: Locale.getDefault()
    } else {
        context.resources.configuration.locales[0] ?: Locale.getDefault()
    }

    private fun appVersionName(context: Context): String {
        val versionName = runCatching {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "Unknown"
        }.getOrDefault("Unknown")
        return if (versionName.endsWith(buildType.versionSuffix)) {
            versionName
        } else {
            "$versionName${buildType.versionSuffix}"
        }
    }
}
