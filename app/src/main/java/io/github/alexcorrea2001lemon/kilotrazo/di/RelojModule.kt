package io.github.alexcorrea2001lemon.kilotrazo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.Reloj
import io.github.alexcorrea2001lemon.kilotrazo.domain.reloj.RelojSistema

@Module
@InstallIn(SingletonComponent::class)
abstract class RelojModule {
    @Binds abstract fun reloj(r: RelojSistema): Reloj
}
