package com.nuevacalifornia.rutas.core.di

import javax.inject.Qualifier

/** Dispatcher para E/S (base de datos, archivos, red). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Dispatcher para trabajo de CPU (hash de contraseñas, cálculos geográficos). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/** Scope que vive lo mismo que la aplicación (carga del seed, simulador). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
