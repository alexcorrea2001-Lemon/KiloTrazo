package io.github.alexcorrea2001lemon.kilotrazo.data.actualizar

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.EstadoPantallaActualizar
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.trasInstalar
import java.io.File
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class InstalacionTest {
    private val l = Lanzamiento("v0.3.0", "Novedades", "https://ejemplo.invalid/a.apk", "https://ejemplo.invalid/a.sha256", 3)

    @Test fun cancelarLaVuelveAOfrecer() = assertEquals(EstadoPantallaActualizar.Disponible("v0.3.0", "Novedades"), trasInstalar(PackageInstaller.STATUS_FAILURE_ABORTED, l))

    @Test fun siFallaSeDice() = assertTrue(trasInstalar(PackageInstaller.STATUS_FAILURE_STORAGE, l) is EstadoPantallaActualizar.Error)

    @Test fun elResultadoLlegaALaPantallaYSeBorraElArchivo() = runBlocking {
        val ctx: Application = ApplicationProvider.getApplicationContext()
        val apk = File(ctx.cacheDir, "a.apk").apply { writeText("apk") }
        val recibido = async(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) { Instalador.resultados.first() }
        ReceptorInstalacion().onReceive(ctx, Intent(Instalador.ACCION).putExtra(Instalador.EXTRA_ARCHIVO, apk.path).putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_ABORTED))
        assertEquals(PackageInstaller.STATUS_FAILURE_ABORTED, recibido.await())
        assertFalse(apk.exists())
    }
}
