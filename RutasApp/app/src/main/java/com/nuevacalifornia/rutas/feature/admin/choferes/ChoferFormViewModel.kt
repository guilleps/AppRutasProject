package com.nuevacalifornia.rutas.feature.admin.choferes

import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioViewModel
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.repository.ChoferRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.comun.Errores
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first

data class ChoferDatos(
    val nombre: String = "",
    val apellido: String = "",
    val dni: String = "",
    val licencia: String = "",
    val categoria: String? = null,
)

enum class CampoChofer { NOMBRE, APELLIDO, DNI, LICENCIA, CATEGORIA }

sealed interface ChoferEvento {
    data class Nombre(val valor: String) : ChoferEvento
    data class Apellido(val valor: String) : ChoferEvento
    data class Dni(val valor: String) : ChoferEvento
    data class Licencia(val valor: String) : ChoferEvento
    data class Categoria(val valor: String) : ChoferEvento
}

/** CU Agregar choferes (32) y Modificar choferes (33). */
@HiltViewModel(assistedFactory = ChoferFormViewModel.Factory::class)
class ChoferFormViewModel @AssistedInject constructor(
    @Assisted id: Long?,
    private val choferRepository: ChoferRepository,
) : FormularioViewModel<ChoferDatos, CampoChofer>(id, ChoferDatos()) {

    init {
        iniciar()
    }

    fun onEvento(evento: ChoferEvento) {
        when (evento) {
            is ChoferEvento.Nombre -> editar(CampoChofer.NOMBRE) { it.copy(nombre = evento.valor.take(50)) }
            is ChoferEvento.Apellido -> editar(CampoChofer.APELLIDO) { it.copy(apellido = evento.valor.take(50)) }
            is ChoferEvento.Dni -> editar(CampoChofer.DNI) { it.copy(dni = evento.valor.filter(Char::isDigit).take(8)) }
            is ChoferEvento.Licencia -> editar(CampoChofer.LICENCIA) {
                it.copy(licencia = evento.valor.filter(Char::isLetterOrDigit).uppercase().take(9))
            }
            is ChoferEvento.Categoria -> editar(CampoChofer.CATEGORIA) { it.copy(categoria = evento.valor) }
        }
    }

    override suspend fun cargar(id: Long): ChoferDatos? = choferRepository.observarChofer(id).first()?.let {
        ChoferDatos(it.nombre, it.apellido, it.dni, it.numeroLicencia, it.categoriaLicencia)
    }

    override fun validar(datos: ChoferDatos): Map<CampoChofer, UiText> = buildMap {
        nombre(datos.nombre)?.let { put(CampoChofer.NOMBRE, it) }
        nombre(datos.apellido)?.let { put(CampoChofer.APELLIDO, it) }
        Errores.formato(datos.dni, Validaciones::esDniValido, R.string.error_dni)?.let { put(CampoChofer.DNI, it) }
        Errores.formato(datos.licencia, Validaciones::esLicenciaValida, R.string.error_licencia)?.let {
            put(CampoChofer.LICENCIA, it)
        }
        if (datos.categoria == null || !Validaciones.esCategoriaLicenciaValida(datos.categoria)) {
            put(CampoChofer.CATEGORIA, Errores.seleccion)
        }
    }

    private fun nombre(valor: String): UiText? =
        Errores.formato(valor, Validaciones::esNombreValido, R.string.error_nombre_invalido)

    override suspend fun persistir(id: Long?, datos: ChoferDatos): Result<Long> = choferRepository.guardar(
        Chofer(
            id = id ?: 0,
            nombre = datos.nombre.trim(),
            apellido = datos.apellido.trim(),
            dni = datos.dni,
            numeroLicencia = datos.licencia,
            categoriaLicencia = checkNotNull(datos.categoria),
        ),
    )

    override fun campoDeError(error: Throwable): CampoChofer? = when ((error as? ErrorDominio.Duplicado)?.campo) {
        ErrorDominio.Campo.DNI -> CampoChofer.DNI
        ErrorDominio.Campo.LICENCIA -> CampoChofer.LICENCIA
        else -> null
    }

    @AssistedFactory
    interface Factory {
        fun create(id: Long?): ChoferFormViewModel
    }
}
