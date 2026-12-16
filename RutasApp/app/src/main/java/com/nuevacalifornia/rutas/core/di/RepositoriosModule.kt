package com.nuevacalifornia.rutas.core.di

import com.nuevacalifornia.rutas.data.archivos.AlmacenFotosPerfil
import com.nuevacalifornia.rutas.data.archivos.AndroidAlmacenFotosPerfil
import com.nuevacalifornia.rutas.data.repository.DefaultCensuraRepository
import com.nuevacalifornia.rutas.data.repository.DefaultChoferRepository
import com.nuevacalifornia.rutas.data.repository.DefaultComentarioRepository
import com.nuevacalifornia.rutas.data.repository.DefaultHorarioRepository
import com.nuevacalifornia.rutas.data.repository.DefaultRutaRepository
import com.nuevacalifornia.rutas.data.repository.DefaultSesionRepository
import com.nuevacalifornia.rutas.data.repository.DefaultTarifaRepository
import com.nuevacalifornia.rutas.data.repository.DefaultUnidadRepository
import com.nuevacalifornia.rutas.data.repository.DefaultUsuarioRepository
import com.nuevacalifornia.rutas.data.repository.SimuladoAuthRepository
import com.nuevacalifornia.rutas.data.seed.CargaInicial
import com.nuevacalifornia.rutas.data.seed.SeedLoader
import com.nuevacalifornia.rutas.data.sesion.AlmacenSesion
import com.nuevacalifornia.rutas.data.sesion.DataStoreAlmacenSesion
import com.nuevacalifornia.rutas.domain.repository.AuthRepository
import com.nuevacalifornia.rutas.domain.repository.CensuraRepository
import com.nuevacalifornia.rutas.domain.repository.ChoferRepository
import com.nuevacalifornia.rutas.domain.repository.ComentarioRepository
import com.nuevacalifornia.rutas.domain.repository.HorarioRepository
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.domain.repository.TarifaRepository
import com.nuevacalifornia.rutas.domain.repository.UnidadRepository
import com.nuevacalifornia.rutas.domain.repository.UsuarioRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Único lugar donde se decide qué implementación usa cada contrato. En la Fase 6 se agrega
 * un módulo "remoto" (API Node) y se elige uno u otro según `BuildConfig.USAR_DATOS_SIMULADOS`,
 * sin tocar dominio ni UI.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoriosModule {
    @Binds abstract fun cargaInicial(impl: SeedLoader): CargaInicial
    @Binds abstract fun almacenSesion(impl: DataStoreAlmacenSesion): AlmacenSesion
    @Binds abstract fun auth(impl: SimuladoAuthRepository): AuthRepository
    @Binds abstract fun sesion(impl: DefaultSesionRepository): SesionRepository
    @Binds abstract fun usuario(impl: DefaultUsuarioRepository): UsuarioRepository
    @Binds abstract fun ruta(impl: DefaultRutaRepository): RutaRepository
    @Binds abstract fun horario(impl: DefaultHorarioRepository): HorarioRepository
    @Binds abstract fun tarifa(impl: DefaultTarifaRepository): TarifaRepository
    @Binds abstract fun chofer(impl: DefaultChoferRepository): ChoferRepository
    @Binds abstract fun unidad(impl: DefaultUnidadRepository): UnidadRepository
    @Binds abstract fun comentario(impl: DefaultComentarioRepository): ComentarioRepository
    @Binds abstract fun censura(impl: DefaultCensuraRepository): CensuraRepository
    @Binds abstract fun fotosPerfil(impl: AndroidAlmacenFotosPerfil): AlmacenFotosPerfil
}
