package br.x99.permissoes

import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Painel X99: mostra o estado das permissões sensíveis dos apps-alvo
 * e abre a tela do sistema para revogar com um toque.
 * (Revogação forçada/appops fica nos scripts ADB em ../scripts.)
 */
class MainActivity : Activity() {

    private val ALVOS = linkedMapOf(
        "com.ubercab.driver" to "Uber Driver",
        "com.app99.driver" to "99 Motorista",
    )

    private val PERMISSOES = linkedMapOf(
        android.Manifest.permission.CAMERA to "Câmera",
        android.Manifest.permission.RECORD_AUDIO to "Microfone",
        android.Manifest.permission.ACCESS_FINE_LOCATION to "Localização precisa",
        android.Manifest.permission.ACCESS_BACKGROUND_LOCATION to "Localização em 2º plano",
    )

    private lateinit var raiz: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }
        setContentView(ScrollView(this).apply { addView(raiz) })
    }

    override fun onResume() {
        super.onResume()
        render() // atualiza ao voltar das Configurações
    }

    private fun render() {
        raiz.removeAllViews()
        raiz.addView(texto("X99 — Permissões", 24f, bold = true))
        raiz.addView(texto("Toque em \"Revogar\" para abrir a tela de permissões do app.", 14f))

        for ((pkg, nome) in ALVOS) {
            val info = pacote(pkg)
            raiz.addView(texto("\n$nome", 20f, bold = true))
            if (info == null) {
                raiz.addView(texto("Não instalado ($pkg)", 14f, cor = Color.GRAY))
                continue
            }
            val pedidas = info.requestedPermissions?.toSet() ?: emptySet()
            for ((perm, rotulo) in PERMISSOES) {
                if (perm !in pedidas) continue
                val concedida = packageManager.checkPermission(perm, pkg) ==
                        PackageManager.PERMISSION_GRANTED
                val uso = ultimoUso(perm, pkg)
                raiz.addView(
                    texto(
                        "• $rotulo: ${if (concedida) "PERMITIDA" else "bloqueada"}$uso",
                        16f,
                        cor = if (concedida) Color.rgb(200, 30, 30) else Color.rgb(20, 130, 60)
                    )
                )
            }
            raiz.addView(Button(this).apply {
                text = "Revogar / ajustar permissões"
                setOnClickListener { abrirPermissoes(pkg) }
            })
        }
    }

    private fun pacote(pkg: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33)
            packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        else @Suppress("DEPRECATION")
            packageManager.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
    } catch (e: PackageManager.NameNotFoundException) { null }

    /** Estado do appop (mostra se foi bloqueado via ADB com "ignore"). */
    private fun ultimoUso(perm: String, pkg: String): String {
        val op = AppOpsManager.permissionToOp(perm) ?: return ""
        return try {
            val uid = packageManager.getApplicationInfo(pkg, 0).uid
            val aom = getSystemService(AppOpsManager::class.java)
            val modo = if (Build.VERSION.SDK_INT >= 29)
                aom.unsafeCheckOpNoThrow(op, uid, pkg)
            else @Suppress("DEPRECATION") aom.checkOpNoThrow(op, uid, pkg)
            when (modo) {
                AppOpsManager.MODE_IGNORED -> "  [appop: ignorado ✓]"
                AppOpsManager.MODE_ERRORED -> "  [appop: negado]"
                else -> ""
            }
        } catch (e: Exception) { "" }
    }

    private fun abrirPermissoes(pkg: String) {
        // Tela direta de permissões (funciona na maioria dos Android 11+);
        // se falhar, cai na tela de detalhes do app.
        val direta = Intent("android.intent.action.MANAGE_APP_PERMISSIONS")
            .putExtra("android.intent.extra.PACKAGE_NAME", pkg)
        try {
            startActivity(direta)
        } catch (e: Exception) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
            )
        }
    }

    private fun texto(s: String, sp: Float, bold: Boolean = false, cor: Int = Color.BLACK) =
        TextView(this).apply {
            text = s
            textSize = sp
            setTextColor(cor)
            gravity = Gravity.START
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
}
