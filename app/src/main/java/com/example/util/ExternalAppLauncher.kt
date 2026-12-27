package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

enum class LaunchResult {
    OPENED_OFFICIAL_APP,
    OPENED_EXTERNAL_BROWSER,
    FALLBACK_TO_RAT_BROWSER,
}

data class ExternalLaunchOutcome(
    val result: LaunchResult,
    val fallbackUrl: String? = null,
    val message: String,
)

object ExternalAppLauncher {

    const val PLAY_STORE_PACKAGE = "com.android.vending"
    const val PLAY_STORE_WEB_URL = "https://play.google.com/store"

    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    const val YOUTUBE_WEB_URL = "https://www.youtube.com"

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun launchPlayStore(context: Context): ExternalLaunchOutcome {
        return launchOfficialOrWeb(
            context = context,
            packageName = PLAY_STORE_PACKAGE,
            appDisplayName = "Google Play",
            webUrl = PLAY_STORE_WEB_URL,
            deepLinkUri = "market://details?id=",
            tryDeepLink = false,
        )
    }

    fun launchYouTube(context: Context): ExternalLaunchOutcome {
        return launchOfficialOrWeb(
            context = context,
            packageName = YOUTUBE_PACKAGE,
            appDisplayName = "YouTube",
            webUrl = YOUTUBE_WEB_URL,
            deepLinkUri = "https://www.youtube.com",
            tryDeepLink = true,
        )
    }

    private fun launchOfficialOrWeb(
        context: Context,
        packageName: String,
        appDisplayName: String,
        webUrl: String,
        deepLinkUri: String,
        tryDeepLink: Boolean,
    ): ExternalLaunchOutcome {
        // 1. Try launching official installed app directly
        val directIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (directIntent != null) {
            directIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(directIntent)
                true
            }.getOrDefault(false)
            if (launched) {
                return ExternalLaunchOutcome(
                    result = LaunchResult.OPENED_OFFICIAL_APP,
                    message = "Abrindo $appDisplayName oficial…",
                )
            }
        }

        // 2. Try package-targeted VIEW intent if applicable (e.g., YouTube official handler)
        if (tryDeepLink && isPackageInstalled(context, packageName)) {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri)).apply {
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching {
                context.startActivity(viewIntent)
                true
            }.getOrDefault(false)
            if (launched) {
                return ExternalLaunchOutcome(
                    result = LaunchResult.OPENED_OFFICIAL_APP,
                    message = "Abrindo $appDisplayName oficial…",
                )
            }
        }

        // 3. Fallback: open official website in default external browser
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedExternal = runCatching {
            if (browserIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(browserIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (openedExternal) {
            return ExternalLaunchOutcome(
                result = LaunchResult.OPENED_EXTERNAL_BROWSER,
                fallbackUrl = webUrl,
                message = "$appDisplayName não instalado — abrindo $webUrl no navegador.",
            )
        }

        // 4. Final fallback: open official website inside internal RAT Browser
        return ExternalLaunchOutcome(
            result = LaunchResult.FALLBACK_TO_RAT_BROWSER,
            fallbackUrl = webUrl,
            message = "$appDisplayName não instalado — abrindo $webUrl no RAT Browser.",
        )
    }
}
