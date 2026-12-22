package com.pinalive.core.command

/**
 * Test sahtesi. [responder] her komutu çıktıya eşler (stateful olabilir).
 * [available] false ise Shizuku-yok simülasyonu.
 */
class FakeShellExecutor(
    private val available: Boolean = true,
    private val responder: (String) -> String = { "" },
) : ShellExecutor {

    val executed = mutableListOf<String>()

    override suspend fun run(command: String): ShellOutput {
        executed += command
        return ShellOutput(text = responder(command), available = available)
    }
}
