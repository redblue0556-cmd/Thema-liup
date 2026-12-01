package com.example.data.iconpack

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R

data class BuiltInGlassIcon(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int
)

enum class SupportedExternalLauncher(
    val displayName: String,
    val packageNames: List<String>,
    val applyAction: String,
    val extraPackageKey: String? = null
) {
    NOVA(
        displayName = "Nova Launcher",
        packageNames = listOf("com.teslacoilsw.launcher"),
        applyAction = "com.teslacoilsw.launcher.APPLY_ICON_PACK",
        extraPackageKey = "com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE"
    ),
    LAWNCHAIR(
        displayName = "Lawnchair",
        packageNames = listOf("app.lawnchair", "ch.deletescape.lawnchair.plah"),
        applyAction = "ch.deletescape.lawnchair.APPLY_ICONS",
        extraPackageKey = "packageName"
    ),
    SMART(
        displayName = "Smart Launcher",
        packageNames = listOf("ginlemon.flowerfree", "ginlemon.flowerpro"),
        applyAction = "ginlemon.smartlauncher.setGSLTHEME",
        extraPackageKey = "package"
    ),
    ACTION(
        displayName = "Action Launcher",
        packageNames = listOf("com.actionlauncher.playstore"),
        applyAction = "com.actionlauncher.playstore.APPLY_ICON_PACK",
        extraPackageKey = "packageName"
    ),
    NIAGARA(
        displayName = "Niagara Launcher",
        packageNames = listOf("bitpit.launcher"),
        applyAction = "bitpit.launcher.APPLY_ICONS",
        extraPackageKey = "packageName"
    )
}

object IconPackCatalog {
    val builtInIcons: List<BuiltInGlassIcon> = listOf(
        BuiltInGlassIcon("phone", "Phone", R.drawable.ic_pack_phone),
        BuiltInGlassIcon("messages", "Messages", R.drawable.ic_pack_messages),
        BuiltInGlassIcon("browser", "Browser", R.drawable.ic_pack_browser),
        BuiltInGlassIcon("camera", "Camera", R.drawable.ic_pack_camera),
        BuiltInGlassIcon("settings", "Settings", R.drawable.ic_pack_settings),
        BuiltInGlassIcon("clock", "Clock", R.drawable.ic_pack_clock),
        BuiltInGlassIcon("calendar", "Calendar", R.drawable.ic_pack_calendar),
        BuiltInGlassIcon("calculator", "Calculator", R.drawable.ic_pack_calculator),
        BuiltInGlassIcon("music", "Music", R.drawable.ic_pack_music),
        BuiltInGlassIcon("gallery", "Gallery", R.drawable.ic_pack_gallery),
        BuiltInGlassIcon("mail", "Mail", R.drawable.ic_pack_mail),
        BuiltInGlassIcon("files", "Files", R.drawable.ic_pack_files)
    )

    fun isLauncherInstalled(context: Context, launcher: SupportedExternalLauncher): Boolean {
        val pm = context.packageManager
        return launcher.packageNames.any { pkg ->
            isPackagePresent(pm, pkg)
        }
    }

    fun applyToLauncher(context: Context, launcher: SupportedExternalLauncher): Boolean {
        val installedPkg = launcher.packageNames.firstOrNull { pkg ->
            isPackagePresent(context.packageManager, pkg)
        }

        val applyIntent = Intent(launcher.applyAction).apply {
            if (launcher == SupportedExternalLauncher.NOVA) {
                putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "GO")
            }
            launcher.extraPackageKey?.let { key ->
                putExtra(key, context.packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launchedSpecific = runCatching {
            context.startActivity(applyIntent)
            true
        }.getOrDefault(false)

        if (launchedSpecific) return true

        // Fallback: open the installed launcher directly so the user can pick Liquid Glass in Look & Feel
        if (installedPkg != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(installedPkg)
                ?: Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(installedPkg, installedPkg)
                }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(launchIntent)
                true
            }.getOrDefault(false)
        }

        return false
    }

    private fun isPackagePresent(pm: PackageManager, packageName: String): Boolean {
        return runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        }.isSuccess
    }
}
