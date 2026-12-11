package com.nuevacalifornia.rutas.data.mapper

import com.nuevacalifornia.rutas.data.local.entity.ChoferEntity
import com.nuevacalifornia.rutas.data.local.entity.ComentarioEntity
import com.nuevacalifornia.rutas.data.local.entity.HorarioEntity
import com.nuevacalifornia.rutas.data.local.entity.PuntoRutaEntity
import com.nuevacalifornia.rutas.data.local.entity.RutaConPuntos
import com.nuevacalifornia.rutas.data.local.entity.RutaEntity
import com.nuevacalifornia.rutas.data.local.entity.TarifaEntity
import com.nuevacalifornia.rutas.data.local.entity.UnidadEntity
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.model.Comentario
import com.nuevacalifornia.rutas.domain.model.Coordenada
import com.nuevacalifornia.rutas.domain.model.Horario
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Sentido
import com.nuevacalifornia.rutas.domain.model.Tarifa
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.model.Unidad
import com.nuevacalifornia.rutas.domain.model.Usuario
import java.time.Instant
import java.time.LocalTime

/* Conversión Entity <-> Domain. La UI y el dominio nunca ven las entidades de Room. */

fun UsuarioEntity.aDominio() = Usuario(
    id = id,
    nombre = nombre,
    apellido = apellido,
    correo = correo,
    celular = celular,
    rol = Rol.valueOf(rol),
    fotoUri = fotoUri,
)

fun RutaConPuntos.aDominio(): Ruta {
    fun puntos(sentido: Sentido) = puntos
        .filter { it.sentido == sentido.name }
        .sortedBy { it.orden }
        .map { Coordenada(it.latitud, it.longitud) }
    return Ruta(
        id = ruta.id,
        letra = ruta.letra,
        nombre = ruta.nombre,
        colorHex = ruta.colorHex,
        recorridoIda = puntos(Sentido.IDA),
        recorridoVuelta = puntos(Sentido.VUELTA),
    )
}

fun Ruta.aEntidad() = RutaEntity(id = id, letra = letra, nombre = nombre, colorHex = colorHex)

fun Ruta.puntosAEntidades(rutaId: Long): List<PuntoRutaEntity> =
    Sentido.entries.flatMap { sentido ->
        recorrido(sentido).mapIndexed { orden, c ->
            PuntoRutaEntity(
                rutaId = rutaId,
                sentido = sentido.name,
                orden = orden,
                latitud = c.latitud,
                longitud = c.longitud,
            )
        }
    }

fun HorarioEntity.aDominio() = Horario(
    id = id,
    rutaId = rutaId,
    horaPrimerBus = minutosAHora(primerBusMinutos),
    horaUltimoBus = minutosAHora(ultimoBusMinutos),
    frecuenciaMinutos = frecuenciaMinutos,
)

fun Horario.aEntidad() = HorarioEntity(
    id = id,
    rutaId = rutaId,
    primerBusMinutos = horaAMinutos(horaPrimerBus),
    ultimoBusMinutos = horaAMinutos(horaUltimoBus),
    frecuenciaMinutos = frecuenciaMinutos,
)

fun TarifaEntity.aDominio() = Tarifa(
    id = id,
    rutaId = rutaId,
    tipo = TipoTarifa.valueOf(tipo),
    precioCentimos = precioCentimos,
    descripcion = descripcion,
    restriccion = restriccion,
)

fun Tarifa.aEntidad() = TarifaEntity(
    id = id,
    rutaId = rutaId,
    tipo = tipo.name,
    precioCentimos = precioCentimos,
    descripcion = descripcion,
    restriccion = restriccion,
)

fun ChoferEntity.aDominio() = Chofer(
    id = id,
    nombre = nombre,
    apellido = apellido,
    dni = dni,
    numeroLicencia = numeroLicencia,
    categoriaLicencia = categoriaLicencia,
)

fun Chofer.aEntidad() = ChoferEntity(
    id = id,
    nombre = nombre,
    apellido = apellido,
    dni = dni,
    numeroLicencia = numeroLicencia,
    categoriaLicencia = categoriaLicencia,
)

fun UnidadEntity.aDominio() = Unidad(
    id = id,
    numero = numero,
    placa = placa,
    capacidad = capacidad,
    rutaId = rutaId,
    choferId = choferId,
)

fun Unidad.aEntidad() = UnidadEntity(
    id = id,
    numero = numero,
    placa = placa,
    capacidad = capacidad,
    rutaId = rutaId,
    choferId = choferId,
)

fun ComentarioEntity.aDominio() = Comentario(
    id = id,
    rutaId = rutaId,
    usuarioId = usuarioId,
    autor = autor,
    texto = texto,
    fecha = Instant.ofEpochMilli(fechaEpochMs),
)

fun Comentario.aEntidad() = ComentarioEntity(
    id = id,
    rutaId = rutaId,
    usuarioId = usuarioId,
    autor = autor,
    texto = texto,
    fechaEpochMs = fecha.toEpochMilli(),
)

fun minutosAHora(minutos: Int): LocalTime = LocalTime.of(minutos / 60, minutos % 60)

fun horaAMinutos(hora: LocalTime): Int = hora.hour * 60 + hora.minute
