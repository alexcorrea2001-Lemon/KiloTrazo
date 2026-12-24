package io.github.alexcorrea2001lemon.kilotrazo.data.icono

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo

/** Cambia el icono de la app activando uno de los tres accesos del manifiesto y desactivando el resto. */
object IconoApp {
    private const val PAQUETE_CODIGO = "io.github.alexcorrea2001lemon.kilotrazo"

    fun alias(l: Logo) = "$PAQUETE_CODIGO.Lanzador_${l.name}"

    private fun activo(context: Context, l: Logo): Boolean =
        when (context.packageManager.getComponentEnabledSetting(ComponentName(context.packageName, alias(l)))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> l == Logo.BASCULA
            else -> false
        }

    /** Solo toca algo si el icono activo no es el elegido. Devuelve si hubo cambio. */
    fun aplicarSiCambia(context: Context, elegido: Logo): Boolean {
        val otros = Logo.entries.filter { it != elegido }
        if (activo(context, elegido) && otros.none { activo(context, it) }) return false
        // Primero se activa el nuevo: así la app nunca se queda sin icono.
        poner(context, elegido, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        otros.forEach { poner(context, it, PackageManager.COMPONENT_ENABLED_STATE_DISABLED) }
        return true
    }

    private fun poner(context: Context, l: Logo, estado: Int) = context.packageManager.setComponentEnabledSetting(
        ComponentName(context.packageName, alias(l)), estado, PackageManager.DONT_KILL_APP,
    )
}
