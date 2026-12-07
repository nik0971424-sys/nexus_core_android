package com.nexus.os.modules.bridge

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

class TermuxBridge(private val context: Context) {
    fun runCommand(command: String, workingDirectory: String = "~/nexus_core"): Result {
        if (command.isBlank()) return Result(false, "Введите команду.")
        val intent = Intent(ACTION_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, TERMUX_RUN_COMMAND_SERVICE)
            putExtra(EXTRA_COMMAND_PATH, TERMUX_BASH_PATH)
            putExtra(EXTRA_ARGUMENTS, arrayOf("-lc", command))
            putExtra(EXTRA_WORKDIR, workingDirectory)
            putExtra(EXTRA_BACKGROUND, false)
        }
        return try {
            context.startService(intent)
            Result(true, "Команда передана Termux.")
        } catch (_: SecurityException) {
            Result(false, "Запуск запрещён. В Termux включите allow-external-apps=true в настройках приложения и повторите попытку.")
        } catch (_: android.content.ActivityNotFoundException) {
            Result(false, "Не найден Termux: установите Termux и разрешите внешние приложения (allow-external-apps=true).")
        }
    }

    fun copyCommand(command: String): Result {
        if (command.isBlank()) return Result(false, "Введите команду для копирования.")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Команда Termux", command))
        return Result(true, "Команда скопирована в буфер обмена.")
    }

    fun openHomeSettings() {
        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    data class Result(val success: Boolean, val message: String)

    private companion object {
        const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
        const val TERMUX_PACKAGE = "com.termux"
        const val TERMUX_BASH_PATH = "/data/data/com.termux/files/usr/bin/bash"
        const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
        const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
        const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
        const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
        const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    }
}
