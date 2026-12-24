package io.github.alexcorrea2001lemon.kilotrazo.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AjustesRepoTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var repo: AjustesRepo

    @Before fun preparar() {
        repo = AjustesRepo(PreferenceDataStoreFactory.create { File(tmp.root, "ajustes.preferences_pb") })
    }

    @Test fun ajustesIniciales() = runBlocking {
        val a = repo.ajustes.first()
        assertEquals(Logo.BASCULA, a.icono)
        assertEquals(UnidadPeso.KG, a.unidadPeso)
        assertEquals(UnidadLongitud.CM, a.unidadLongitud)
        assertEquals(false, a.bloqueo)
        assertEquals(Tema.AUTOMATICO, a.tema)
    }

    @Test fun lasUnidadesYElIconoSeRecuerdan() = runBlocking {
        repo.unidadPeso(UnidadPeso.LB)
        repo.unidadLongitud(UnidadLongitud.IN)
        repo.icono(Logo.CINTA)
        val a = repo.ajustes.first()
        assertEquals(listOf(UnidadPeso.LB, UnidadLongitud.IN, Logo.CINTA), listOf(a.unidadPeso, a.unidadLongitud, a.icono))
    }

    @Test fun laAlturaEsOpcionalYSePuedeQuitar() = runBlocking {
        assertEquals(null, repo.ajustes.first().altura)
        repo.altura(17_800)
        assertEquals(17_800, repo.ajustes.first().altura)
        repo.altura(null)
        assertEquals(null, repo.ajustes.first().altura)
    }
}
