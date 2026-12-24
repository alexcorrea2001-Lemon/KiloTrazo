// Las pruebas de ViewModel usan tiempo real (runBlocking) porque Room responde desde hilos propios.
package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.alexcorrea2001lemon.kilotrazo.data.RelojFijo
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.AjustesRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.dbPrueba
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.FakeNube
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Sincronizador
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.SyncDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DeshacerRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.MedidasRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PapeleraRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.PesosRepo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar.Guardado
import java.io.File
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
abstract class BaseUi {
    @get:Rule val tmp = TemporaryFolder()
    protected val ctx: Application get() = ApplicationProvider.getApplicationContext()
    protected lateinit var db: KiloTrazoDb
    protected lateinit var reloj: RelojFijo
    protected lateinit var pesos: PesosRepo
    protected lateinit var medidas: MedidasRepo
    protected lateinit var papelera: PapeleraRepo
    protected lateinit var deshacer: DeshacerRepo
    protected lateinit var ajustes: AjustesRepo

    protected val nube = FakeNube()
    protected lateinit var dbSync: SyncDb
    protected lateinit var drive: Sincronizador

    @Before fun prepararBase() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = dbPrueba()
        reloj = RelojFijo()
        pesos = PesosRepo(db, reloj) {}
        medidas = MedidasRepo(db, reloj) {}
        papelera = PapeleraRepo(db, reloj) {}
        deshacer = DeshacerRepo(db, reloj) {}
        ajustes = AjustesRepo(PreferenceDataStoreFactory.create { File(tmp.root, "ajustes.preferences_pb") })
        dbSync = Room.inMemoryDatabaseBuilder(ctx, SyncDb::class.java).allowMainThreadQueries().build()
        drive = Sincronizador(db, dbSync.sync(), reloj, CopiaLocal(db, ajustes) {}, CopiasPrevias(ctx) { ByteArray(32) }, { nube }, {})
        runBlocking { medidas.prepararTipos() }
    }

    /** Los ViewModel de la prueba: se cierran antes que la base de datos, para que ninguno siga leyendo de ella. */
    private val vivos = ViewModelStore()
    private var cuantos = 0
    private val tareas = mutableListOf<Job>()
    protected fun <T : ViewModel> crear(vm: T): T { vivos.put("vm${cuantos++}", vm); tareas += vm.viewModelScope.coroutineContext.job; return vm }

    /** Cancelar no es terminar: si algo sigue en marcha al soltar el hilo principal, falla la prueba siguiente. */
    @After fun cerrarBase() {
        vivos.clear()
        runBlocking { withTimeoutOrNull(10_000) { tareas.joinAll() } }
        db.close(); dbSync.close(); Dispatchers.resetMain()
    }

    protected suspend fun conPeso(dia: Int, gramos: Int) =
        (pesos.guardar(DatosPeso(d(dia), LocalTime.of(8, 0), gramos)) as Guardado).ids.single()
    protected suspend fun conMedida(tipo: String, dia: Int, valor: Int) =
        (medidas.guardar(d(dia), null, mapOf(tipo to valor), "") as Guardado).ids.single()

    /** Espera (como mucho 20 s: en GitHub las pruebas comparten máquina con Lint y R8) a que el flujo cumpla la condición. */
    protected suspend fun <T> Flow<T>.hasta(cumple: (T) -> Boolean): T {
        var ultimo: Any? = "nada"
        val r = withTimeoutOrNull(20_000) { listOf(onEach { ultimo = it }.first(cumple)) } ?: throw AssertionError("No llega lo esperado. Lo último: $ultimo")
        return r.single()
    }
}
