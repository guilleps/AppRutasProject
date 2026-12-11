package com.nuevacalifornia.rutas.feature.admin.comun

import androidx.compose.runtime.Composable
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.LocalAvisos
import com.nuevacalifornia.rutas.core.ui.RecolectarEfectos
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioEfecto
import kotlinx.coroutines.flow.Flow

/** Al guardar (o si el registro ya no existe) muestra el mensaje y vuelve a la lista. */
@Composable
fun EfectosFormulario(efectos: Flow<FormularioEfecto>, onCerrar: () -> Unit) {
    val avisos = LocalAvisos.current
    RecolectarEfectos(efectos) { efecto ->
        when (efecto) {
            is FormularioEfecto.Guardado -> avisos.mostrar(efecto.mensaje)
            FormularioEfecto.NoEncontrado -> avisos.mostrar(UiText.de(R.string.form_no_encontrado))
        }
        onCerrar()
    }
}

/** Mensajes de una lista (eliminación exitosa o error). */
@Composable
fun MensajesLista(mensajes: Flow<UiText>) {
    val avisos = LocalAvisos.current
    RecolectarEfectos(mensajes) { avisos.mostrar(it) }
}
