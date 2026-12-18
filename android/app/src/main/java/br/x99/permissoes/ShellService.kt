package br.x99.permissoes

import kotlin.system.exitProcess

/** Roda no processo do Shizuku (privilegio de shell / ADB). */
class ShellService : IShellService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(cmd: String): String {
        val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        val code = p.waitFor()
        return buildString {
            append(out)
            if (err.isNotBlank()) append(err)
            if (code != 0) append("(codigo $code)\n")
        }
    }
}
