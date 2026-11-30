package dev.aprax.tokenharbor

import android.content.Context
import android.content.Intent

object TermuxBridge {
    private const val TERMUX_PACKAGE = "com.termux"
    private const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    private const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"

    private const val TERMUX_BASH = "/data/data/com.termux/files/usr/bin/bash"
    private const val PROJECT_DIR = "/data/data/com.termux/files/home/tokenharbor-rotator"
    private const val START_SCRIPT = "$PROJECT_DIR/android-manager/termux-start.sh"

    fun startManager(context: Context): Result<Unit> = runCatching {
        val intent = Intent(ACTION_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, "com.termux.app.RunCommandService")
            putExtra(EXTRA_PATH, TERMUX_BASH)
            putExtra(EXTRA_ARGUMENTS, arrayOf(START_SCRIPT))
            putExtra(EXTRA_WORKDIR, PROJECT_DIR)
            putExtra(EXTRA_BACKGROUND, true)
        }
        context.startService(intent)
            ?: error("Termux command service could not be started")
    }
}
