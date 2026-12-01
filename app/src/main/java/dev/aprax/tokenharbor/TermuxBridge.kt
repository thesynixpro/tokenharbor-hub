package dev.aprax.tokenharbor

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Secure bridge to the official Termux RUN_COMMAND service. */
object TermuxBridge {
    private const val TERMUX_PACKAGE = "com.termux"
    private const val TERMUX_SERVICE = "com.termux.app.RunCommandService"
    private const val TERMUX_PERMISSION = "com.termux.permission.RUN_COMMAND"

    private const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    private const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"

    private const val TERMUX_BASH = "/data/data/com.termux/files/usr/bin/bash"
    private const val PROJECT_DIR = "/data/data/com.termux/files/home/tokenharbor-rotator"
    private const val START_SCRIPT = "$PROJECT_DIR/android-manager/termux-start.sh"

    @Suppress("DEPRECATION")
    fun startManager(context: Context): Result<Unit> = runCatching {
        val packageManager = context.packageManager

        try {
            packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            throw IllegalStateException(
                "Termux ইনস্টল পাওয়া যায়নি। com.termux package-সহ official Termux install/update করে একবার খুলুন।"
            )
        }

        val serviceComponent = ComponentName(TERMUX_PACKAGE, TERMUX_SERVICE)
        val serviceInfo = try {
            packageManager.getServiceInfo(serviceComponent, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            throw IllegalStateException(
                "আপনার Termux build-এ RunCommandService পাওয়া যায়নি। Official Termux (v0.95 বা newer) update/install করুন।"
            )
        }
        if (!serviceInfo.enabled || !serviceInfo.applicationInfo.enabled || !serviceInfo.exported) {
            throw IllegalStateException(
                "Termux-এর RUN_COMMAND service disabled বা exported নয়। Official Termux install/update করে আবার চেষ্টা করুন।"
            )
        }

        if (context.checkSelfPermission(TERMUX_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException(
                "RUN_COMMAND permission দেওয়া নেই। Android Settings → Apps → Token Harbor Manager → Permissions → Additional permissions → ‘Run commands in Termux environment’ Allow করুন।"
            )
        }

        val intent = Intent(ACTION_RUN_COMMAND).apply {
            component = serviceComponent
            putExtra(EXTRA_PATH, TERMUX_BASH)
            putExtra(EXTRA_ARGUMENTS, arrayOf(START_SCRIPT))
            putExtra(EXTRA_WORKDIR, PROJECT_DIR)
            putExtra(EXTRA_BACKGROUND, true)
        }

        val started = try {
            // Termux's documented RUN_COMMAND API uses Context.startService().
            context.startService(intent)
        } catch (error: SecurityException) {
            throw SecurityException(
                "Android Termux command permission আটকে দিয়েছে। Token Harbor Manager-এর RUN_COMMAND permission Allow আছে কি না দেখুন।",
                error
            )
        } catch (error: IllegalStateException) {
            throw IllegalStateException(
                "Android Termux service চালু করতে পারেনি। Termux একবার খুলুন, এরপর Battery restriction off করে আবার চেষ্টা করুন।",
                error
            )
        }

        if (started == null) {
            throw IllegalStateException(
                "Termux service পাওয়া গেছে, কিন্তু Android startService null দিয়েছে। Termux app update করুন, একবার খুলুন, তারপর আবার চেষ্টা করুন।"
            )
        }
    }
}
