package io.github.alexcorrea2001lemon.kilotrazo

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.db.ClaveDb
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Bloqueo
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Cerrojo
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.LocalBloqueada
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.PantallaBloqueo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.CapaHecho
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.LocalAlternarValores
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.LocalDiscreto
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.AppKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Bienvenida
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Rutas
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.SinClave
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()

    /** Mientras sea false no se toca [vm]: crearlo abre la base de datos. */
    private var hayClave = false

    /** Si la app llevaba abierta desde ayer, al volver se prepara el día nuevo. */
    override fun onStart() {
        super.onStart()
        if (hayClave) vm.alVolver()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val arranque = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hayClave = claveComprobada || ClaveDb.sePuedeAbrir(this)
        claveComprobada = hayClave
        if (!hayClave) {
            setContent { KiloTrazoTheme(Ajustes()) { SinClave(alReintentar = ::recreate) { ClaveDb.empezarDeCero(this, System.currentTimeMillis()).also { if (it) volverAAbrir() } } } }
            return
        }
        arranque.setKeepOnScreenCondition { vm.ajustes.value == null }
        setContent {
            val ajustes by vm.ajustes.collectAsStateWithLifecycle()
            val a = ajustes ?: return@setContent
            val bloqueada by Cerrojo.bloqueada.collectAsStateWithLifecycle()
            val cerrada = a.bloqueo && bloqueada
            SideEffect {
                Cerrojo.esperaMs = a.bloqueoTras.ms
                if (a.ocultarEnRecientes) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            KiloTrazoTheme(a) {
                CompositionLocalProvider(
                    LocalDiscreto provides a.modoDiscreto,
                    LocalBloqueada provides cerrada,
                    // Ocultar es inmediato; para volver a ver los valores se pide la huella o el PIN.
                    LocalAlternarValores provides { if (a.modoDiscreto) Bloqueo.siEresTu(this, "Mostrar los valores") { vm.mostrarValores() } else vm.ocultarValores() },
                ) {
                    Box(Modifier.fillMaxSize()) {
                        // Mientras está bloqueada, lo de debajo no se lee con TalkBack.
                        Box(if (cerrada) Modifier.clearAndSetSemantics { } else Modifier) {
                            val destino by vm.destino.collectAsStateWithLifecycle()
                            if (a.bienvenidaVista) AppKiloTrazo(destino, alLlegar = { vm.destino.value = null }, alDeshacer = vm::ofrecerDeshacer)
                            else Bienvenida(a, hiltViewModel(), alTerminar = { vm.terminarBienvenida(Rutas.ALTURA) }, alDrive = { vm.terminarBienvenida(Rutas.DRIVE) }, alRestaurar = { vm.terminarBienvenida(Rutas.DATOS) })
                        }
                        if (!cerrada) CapaHecho() else PantallaBloqueo(a.icono)
                    }
                }
            }
        }
    }

    /** En un proceso nuevo: en este puede quedar abierta la base de datos de antes, con su clave. */
    private fun volverAAbrir() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        Runtime.getRuntime().exit(0)
    }

    private companion object {
        /** Una vez por proceso: con la base ya abierta, girar el móvil no debe volver a preguntarlo. */
        var claveComprobada = false
    }
}
