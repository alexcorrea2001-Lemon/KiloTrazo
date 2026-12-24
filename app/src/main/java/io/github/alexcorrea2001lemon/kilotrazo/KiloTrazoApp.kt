package io.github.alexcorrea2001lemon.kilotrazo

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.icono.IconoApp
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Cerrojo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class KiloTrazoApp : Application(), Configuration.Provider {
    @Inject lateinit var fabricaTrabajos: HiltWorkerFactory
    @Inject lateinit var ajustes: AjustesRepo

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(fabricaTrabajos).build()

    override fun onCreate() {
        super.onCreate()
        // Si la app se cerró de golpe con los valores a la vista (con la huella), vuelven a ocultarse.
        alcance.launch { runCatching { ajustes.volverADiscretoSiTemporal() } }
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = Cerrojo.alVolver()

            override fun onStop(owner: LifecycleOwner) {
                Cerrojo.alSalir()
                alcance.launch {
                    runCatching { ajustes.volverADiscretoSiTemporal() }
                    // El icono se cambia al salir: así el lanzador lo recoge enseguida y la app no se cierra a medio ajuste.
                    runCatching { IconoApp.aplicarSiCambia(this@KiloTrazoApp, ajustes.ajustes.first().icono) }
                }
            }
        })
    }
}
