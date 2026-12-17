package vn.antiscam.core.security.registry

import vn.antiscam.core.security.model.InstallSourceCategory

/**
 * Classifies Android package installer/initiator names into trusted stores vs sideloading.
 */
object InstallSourceClassifier {

    private const val GOOGLE_PLAY_STORE = "com.android.vending"

    private val OEM_APP_STORES: Set<String> = setOf(
        "com.sec.android.app.samsungapps",
        "com.xiaomi.market",
        "com.xiaomi.mipicks",
        "com.heytap.market",
        "com.oppo.market",
        "com.vivo.appstore",
        "com.huawei.appmarket"
    )

    private val BROWSER_OR_CHAT_SOURCES: Set<String> = setOf(
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.microsoft.emmx",
        "com.zing.zalo",
        "com.facebook.orca",
        "org.telegram.messenger",
        "com.viber.voip",
        "com.sec.android.app.myfiles",
        "com.google.android.apps.nbu.files",
        "com.android.providers.downloads.ui",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.samsung.android.packageinstaller"
    )

    private const val ADB_SHELL_PACKAGE = "com.android.shell"

    fun classify(
        installerPackageName: String?,
        initiatingPackageName: String? = null,
        isSystemApp: Boolean = false
    ): InstallSourceCategory {
        if (isSystemApp) return InstallSourceCategory.SYSTEM_APP

        val installer = installerPackageName?.lowercase()?.trim()
        val initiator = initiatingPackageName?.lowercase()?.trim()

        return when {
            installer == GOOGLE_PLAY_STORE -> InstallSourceCategory.PLAY_STORE
            installer in OEM_APP_STORES -> InstallSourceCategory.OEM_APP_STORE
            installer == ADB_SHELL_PACKAGE || initiator == ADB_SHELL_PACKAGE ->
                InstallSourceCategory.SIDELOAD_ADB
            initiator in BROWSER_OR_CHAT_SOURCES || installer in BROWSER_OR_CHAT_SOURCES ->
                InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT
            else -> InstallSourceCategory.SIDELOAD_UNKNOWN
        }
    }
}
