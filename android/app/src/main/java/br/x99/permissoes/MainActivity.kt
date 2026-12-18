package br.x99.permissoes

import android.app.Activity
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import rikka.shizuku.Shizuku

/**
 * X99 — bloqueio de câmera e microfone de apps-alvo.
 * O bloqueio usa o Shizuku (privilégio de shell, igual ao ADB) para rodar
 * pm revoke + appops ignore + flag user-fixed, os mesmos comandos de scripts/revogar.bat.
 */
class MainActivity : Activity() {

    private val ALVOS = linkedMapOf(
        "com.ubercab.driver" to "Uber Driver",
        "com.app99.driver" to "99 Motorista",
    )

    private val BLOQUEAR = linkedMapOf(
        "android.permission.CAMERA" to "CAMERA",
        "android.permission.RECORD_AUDIO" to "RECORD_AUDIO",
    )

    private val MOSTRAR = linkedMapOf(
        android.Manifest.permission.CAMERA to "Câmera",
        android.Manifest.permission.RECORD_AUDIO to "Microfone",
        android.Manifest.permission.ACCESS_FINE_LOCATION to "Localização precisa",
        android.Manifest.permission.ACCESS_BACKGROUND_LOCATION to "Localização em 2º plano",
    )

    private val REQ_SHIZUKU = 99
    private val PACOTE_VALIDO = Regex("^[A-Za-z0-9_.]+$")

    private lateinit var raiz: LinearLayout
    private lateinit var log: TextView
    private var shell: IShellService? = null

    private val conexao = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                shell = IShellService.Stub.asInterface(binder)
                runOnUiThread { render() }
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            shell = null
            runOnUiThread { render() }
        }
    }

    private val argsServico by lazy {
        Shizuku.UserServiceArgs(ComponentName(packageName, ShellService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(false)
            .version(2)
    }

    private val ouvinteBinder = Shizuku.OnBinderReceivedListener { runOnUiThread { conectarSeLiberado() } }
    private val ouvinteBinderMorto = Shizuku.OnBinderDeadListener { shell = null; runOnUiThread { render() } }
    private val ouvintePermissao = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == REQ_SHIZUKU && result == PackageManager.PERMISSION_GRANTED) {
            runOnUiThread { conectarSeLiberado() }
        } else runOnUiThread { render() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }
        log = texto("", 12f, cor = Color.DKGRAY).apply { typeface = Typeface.MONOSPACE }
        setContentView(ScrollView(this).apply { addView(raiz) })

        Shizuku.addBinderReceivedListenerSticky(ouvinteBinder)
        Shizuku.addBinderDeadListener(ouvinteBinderMorto)
        Shizuku.addRequestPermissionResultListener(ouvintePermissao)
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(ouvinteBinder)
        Shizuku.removeBinderDeadListener(ouvinteBinderMorto)
        Shizuku.removeRequestPermissionResultListener(ouvintePermissao)
        if (shell != null) try { Shizuku.unbindUserService(argsServico, conexao, true) } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    // ---------- Shizuku ----------

    private fun shizukuAtivo(): Boolean = try { Shizuku.pingBinder() } catch (_: Exception) { false }

    private fun shizukuLiberado(): Boolean =
        shizukuAtivo() && !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED

    private fun conectarSeLiberado() {
        if (shizukuLiberado() && shell == null) {
            try { Shizuku.bindUserService(argsServico, conexao) } catch (e: Exception) { anotar("Erro ao conectar: ${e.message}") }
        }
        render()
    }

    private fun pedirShizuku() {
        when {
            !shizukuAtivo() -> anotar("Shizuku não está rodando. Abra o app Shizuku e toque em Iniciar.")
            Shizuku.isPreV11() -> anotar("Versão do Shizuku muito antiga. Atualize.")
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> conectarSeLiberado()
            Shizuku.shouldShowRequestPermissionRationale() -> anotar("Permissão negada antes. Libere o X99 dentro do app Shizuku.")
            else -> Shizuku.requestPermission(REQ_SHIZUKU)
        }
    }

    // ---------- Bloqueio / restauração ----------

    private fun comandosBloqueio(pkg: String) = BLOQUEAR.flatMap { (perm, op) ->
        listOf(
            "pm revoke $pkg $perm",
            "appops set $pkg $op ignore",
            "pm set-permission-flags $pkg $perm user-fixed",
        )
    }

    private fun comandosRestauracao(pkg: String) = BLOQUEAR.flatMap { (perm, op) ->
        listOf(
            "pm clear-permission-flags $pkg $perm user-fixed",
            "appops set $pkg $op default",
            "pm grant $pkg $perm",
        )
    }

    private fun executar(titulo: String, gerar: (String) -> List<String>) {
        val s = shell ?: run { anotar("Conecte o Shizuku primeiro."); return }
        val pacotes = ALVOS.keys.filter { pacote(it) != null && PACOTE_VALIDO.matches(it) }
        if (pacotes.isEmpty()) { anotar("Nenhum app-alvo instalado."); return }
        anotar("== $titulo ==")
        Thread {
            for (pkg in pacotes) {
                for (cmd in gerar(pkg)) {
                    val saida = try { s.exec(cmd).trim() } catch (e: Exception) { "erro: ${e.message}" }
                    runOnUiThread { anotar("$ $cmd" + if (saida.isNotEmpty()) "\n  $saida" else "") }
                }
            }
            runOnUiThread { anotar("Concluído."); render() }
        }.start()
    }

    // ---------- Tela ----------

    private fun render() {
        raiz.removeAllViews()
        raiz.addView(texto("X99 — Permissões", 24f, bold = true))

        val (statusTxt, statusCor) = when {
            shell != null -> "Shizuku: conectado ✓" to Color.rgb(20, 130, 60)
            shizukuLiberado() -> "Shizuku: liberado, conectando…" to Color.rgb(200, 120, 0)
            shizukuAtivo() -> "Shizuku: rodando, falta liberar o X99" to Color.rgb(200, 120, 0)
            else -> "Shizuku: não encontrado / parado" to Color.rgb(200, 30, 30)
        }
        raiz.addView(texto(statusTxt, 16f, bold = true, cor = statusCor))
        if (shell == null) raiz.addView(botao("Conectar ao Shizuku") { pedirShizuku() })

        for ((pkg, nome) in ALVOS) {
            val info = pacote(pkg)
            raiz.addView(texto("\n$nome", 20f, bold = true))
            if (info == null) {
                raiz.addView(texto("Não instalado ($pkg)", 14f, cor = Color.GRAY))
                continue
            }
            val pedidas = info.requestedPermissions?.toSet() ?: emptySet()
            for ((perm, rotulo) in MOSTRAR) {
                if (perm !in pedidas) continue
                val concedida = packageManager.checkPermission(perm, pkg) == PackageManager.PERMISSION_GRANTED
                val op = modoOp(perm, pkg)
                val bloqueada = !concedida || op == AppOpsManager.MODE_IGNORED || op == AppOpsManager.MODE_ERRORED
                val extra = if (op == AppOpsManager.MODE_IGNORED) "  [appop ignorado]" else ""
                raiz.addView(texto(
                    "• $rotulo: ${if (bloqueada) "bloqueada" else "PERMITIDA"}$extra", 16f,
                    cor = if (bloqueada) Color.rgb(20, 130, 60) else Color.rgb(200, 30, 30)
                ))
            }
            raiz.addView(botao("Abrir permissões do sistema") { abrirPermissoes(pkg) })
        }

        raiz.addView(texto("", 8f))
        raiz.addView(botao("BLOQUEAR câmera e microfone", shell != null) {
            executar("Bloqueando", ::comandosBloqueio)
        })
        raiz.addView(botao("Restaurar câmera e microfone", shell != null) {
            executar("Restaurando", ::comandosRestauracao)
        })
        raiz.addView(texto(
            "Atenção: sem câmera o Uber não aceita a selfie de verificação. " +
                    "Restaure antes de ficar online se ele pedir.", 12f, cor = Color.GRAY))
        raiz.addView(texto("\nRegistro", 14f, bold = true))
        raiz.addView(log)
    }

    private fun anotar(msg: String) {
        log.append(msg + "\n")
    }

    private fun pacote(pkg: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33)
            packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        else @Suppress("DEPRECATION")
            packageManager.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
    } catch (_: PackageManager.NameNotFoundException) { null }

    private fun modoOp(perm: String, pkg: String): Int {
        val op = AppOpsManager.permissionToOp(perm) ?: return AppOpsManager.MODE_DEFAULT
        return try {
            val uid = packageManager.getApplicationInfo(pkg, 0).uid
            val aom = getSystemService(AppOpsManager::class.java)
            if (Build.VERSION.SDK_INT >= 29) aom.unsafeCheckOpNoThrow(op, uid, pkg)
            else @Suppress("DEPRECATION") aom.checkOpNoThrow(op, uid, pkg)
        } catch (_: Exception) { AppOpsManager.MODE_DEFAULT }
    }

    private fun abrirPermissoes(pkg: String) {
        val direta = Intent("android.intent.action.MANAGE_APP_PERMISSIONS")
            .putExtra("android.intent.extra.PACKAGE_NAME", pkg)
        try { startActivity(direta) } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
        }
    }

    private fun botao(t: String, ativo: Boolean = true, acao: () -> Unit) = Button(this).apply {
        text = t
        isEnabled = ativo
        setOnClickListener { acao() }
    }

    private fun texto(s: String, sp: Float, bold: Boolean = false, cor: Int = Color.BLACK) =
        TextView(this).apply {
            text = s
            textSize = sp
            setTextColor(cor)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
}
