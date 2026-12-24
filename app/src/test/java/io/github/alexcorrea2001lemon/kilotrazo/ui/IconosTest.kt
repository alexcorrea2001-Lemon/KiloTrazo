package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.icono.IconoApp
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.recursoIcono
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.hypot

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconosTest {
    private val ctx: Application = ApplicationProvider.getApplicationContext()

    private fun radioMaximo(recurso: Int): Double {
        val lado = 432
        val b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
        ContextCompat.getDrawable(ctx, recurso)!!.apply { setBounds(0, 0, lado, lado); draw(Canvas(b)) }
        var max = 0.0
        for (y in 0 until lado) for (x in 0 until lado) {
            if (b.getPixel(x, y) ushr 24 > 25) max = maxOf(max, hypot(x + 0.5 - lado / 2, y + 0.5 - lado / 2))
        }
        return max
    }

    /** El recorte redondo de Android solo garantiza un círculo de 33 dp de radio (132 px de 432). */
    @Test fun lasFigurasCabenEnElRecorteRedondo() = Logo.entries.forEach { l ->
        val r = radioMaximo(recursoIcono(l).second)
        assertTrue("${l.name}: $r", r in 100.0..132.0)
    }

    private fun activos() = Logo.entries.filter {
        when (ctx.packageManager.getComponentEnabledSetting(ComponentName(ctx.packageName, IconoApp.alias(it)))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> it == Logo.BASCULA
            else -> false
        }
    }

    @Test fun siempreHayUnSoloIcono() {
        assertEquals(listOf(Logo.BASCULA), activos())
        assertFalse("la Báscula ya está puesta", IconoApp.aplicarSiCambia(ctx, Logo.BASCULA))
        assertTrue(IconoApp.aplicarSiCambia(ctx, Logo.CINTA))
        assertEquals(listOf(Logo.CINTA), activos())
        assertFalse(IconoApp.aplicarSiCambia(ctx, Logo.CINTA))
    }
}
