package com.pinalive.core.command

import com.pinalive.core.shizuku.PinAliveUserService
import com.pinalive.core.shizuku.ShizukuManager

/** [ShellExecutor]'ın Shizuku UserService ile gerçek implementasyonu. */
class ShizukuShellExecutor(private val shizuku: ShizukuManager) : ShellExecutor {

    override suspend fun run(command: String): ShellOutput {
        val output = shizuku.exec(command)
        return when {
            output == null ->
                ShellOutput(text = "", available = false)
            output.startsWith(PinAliveUserService.EXEC_ERROR_PREFIX) ->
                ShellOutput(text = output, available = false)
            else ->
                ShellOutput(text = output, available = true)
        }
    }
}
