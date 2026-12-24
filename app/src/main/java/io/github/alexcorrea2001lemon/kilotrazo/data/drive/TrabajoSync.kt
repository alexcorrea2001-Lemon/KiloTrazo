package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.AvisoCambios
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/** Guarda en Drive en segundo plano y en silencio. Lo que haya que saber se ve al abrir la app. */
@HiltWorker
class TrabajoSync @AssistedInject constructor(@Assisted context: Context, @Assisted params: WorkerParameters, private val sincronizador: Sincronizador) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val r = sincronizador.sincronizar()
        return if (r is ResultadoSync.Fallo && r.reintentar && runAttemptCount < INTENTOS) Result.retry() else Result.success()
    }

    companion object {
        private const val PERIODICO = "drive_periodico"
        private const val PRONTO = "drive_pronto"
        private const val INTENTOS = 5
        private const val HORAS = 12L
        private const val ESPERA = 30L

        private fun condiciones(soloWifi: Boolean) = Constraints.Builder().setRequiredNetworkType(if (soloWifi) NetworkType.UNMETERED else NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build()

        fun programar(context: Context, conectado: Boolean, soloWifi: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!conectado) { wm.cancelUniqueWork(PERIODICO); wm.cancelUniqueWork(PRONTO); return }
            val p = PeriodicWorkRequestBuilder<TrabajoSync>(HORAS, TimeUnit.HOURS).setConstraints(condiciones(soloWifi)).setInitialDelay(HORAS, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(PERIODICO, ExistingPeriodicWorkPolicy.UPDATE, p)
        }

        /** Dentro de medio minuto; si llega otro cambio antes, se vuelve a esperar y van juntos. */
        fun pronto(context: Context, soloWifi: Boolean, segundos: Long = ESPERA) {
            val p = OneTimeWorkRequestBuilder<TrabajoSync>().setInitialDelay(segundos, TimeUnit.SECONDS).setConstraints(condiciones(soloWifi)).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, ESPERA, TimeUnit.SECONDS).build()
            WorkManager.getInstance(context).enqueueUniqueWork(PRONTO, ExistingWorkPolicy.REPLACE, p)
        }
    }
}

/** Escucha los cambios en los registros. Sin Drive conectado no hace nada. */
@Singleton
class AvisoDrive @Inject constructor(@ApplicationContext private val context: Context, private val sync: Provider<SyncDao>) : AvisoCambios {
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun cambio() {
        alcance.launch {
            // Un fallo aquí nunca debe estropear lo que se acaba de guardar en el móvil.
            runCatching {
                val m = sync.get().meta.first()
                if (Meta.CUENTA !in m) return@runCatching
                sync.get().meta(Meta.PENDIENTE, "1")
                TrabajoSync.pronto(context, Meta.SOLO_WIFI in m)
            }
        }
    }
}
