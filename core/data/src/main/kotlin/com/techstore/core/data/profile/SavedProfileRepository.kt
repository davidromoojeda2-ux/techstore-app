package com.techstore.core.data.profile

import android.database.SQLException
import com.techstore.core.database.BranchEntity
import com.techstore.core.database.LocalDatabase
import com.techstore.core.database.ProfileDao
import com.techstore.core.database.ProfileEntity
import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.security.TokenStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant

/**
 * El perfil, siempre desde la base del equipo. Cada fila guarda de quién es (`sub`): solo la ve esa persona.
 *
 * La base se abre al usarla, fuera del hilo principal.
 */
internal class SavedProfileRepository(
    private val server: ProfileServer,
    private val tokens: TokenStore,
    private val database: LocalDatabase,
    private val now: () -> Instant,
) : ProfileRepository {
    override val saved: Flow<SavedProfile?> =
        flow {
            val sub = tokens.read()?.subject
            emitAll(if (sub == null) flowOf(null) else mine(sub).map(::read))
        }.retryWhen { cause, _ ->
            cause.isFromStorage().also {
                if (it) {
                    emit(null)
                    delay(REOPEN_MILLIS)
                }
            }
        }.flowOn(Dispatchers.IO)

    override suspend fun refresh(): RefreshResult =
        withContext(Dispatchers.IO) {
            val sub = tokens.read()?.subject
            when (val fetched = server.fetch()) {
                is Fetched.Profile -> {
                    if (sub != null && store(sub, fetched)) {
                        RefreshResult.Updated
                    } else {
                        RefreshResult.Failed(code = null)
                    }
                }

                is Fetched.Nothing -> {
                    fetched.reason
                }
            }
        }

    /** Lo guardado por otra persona se borra antes de mostrar nada. */
    private suspend fun mine(sub: String) =
        database.use { profiles ->
            if (isSignedIn(sub)) profiles().apply { keepOnly(sub) }.observe(sub) else flowOf(emptyMap())
        }

    /** False si el equipo no pudo guardar, por ejemplo por falta de espacio, o si [sub] ya no tiene la sesión. */
    private suspend fun store(
        sub: String,
        profile: Fetched.Profile,
    ): Boolean =
        try {
            database.use { profiles -> isSignedIn(sub).also { if (it) profiles().save(sub, profile) } }
        } catch (_: SQLException) {
            false
        } catch (_: IOException) {
            false
        }

    private suspend fun ProfileDao.save(
        sub: String,
        fetched: Fetched.Profile,
    ) = replace(
        ProfileEntity(
            sub = sub,
            userId = fetched.value.userId.toString(),
            displayName = fetched.value.displayName,
            updatedAt = now().toEpochMilli(),
            access = fetched.account?.toSaved() ?: accessOf(sub),
        ),
        fetched.value.branches.map { BranchEntity(it.id.toString(), it.name) },
    )

    private fun read(rows: Map<ProfileEntity, List<BranchEntity>>): SavedProfile? =
        rows.entries.firstOrNull()?.let { (profile, branches) ->
            SavedProfile(
                MyProfile(
                    displayName = profile.displayName,
                    branches = branches.map { Branch(it.id, it.name) },
                    profiles = assignedProfiles(profile.access),
                ),
                Instant.ofEpochMilli(profile.updatedAt),
            )
        }

    private fun isSignedIn(sub: String) = tokens.read()?.subject == sub

    // Room lanza IllegalStateException si la base se borra mientras se lee. Una cancelación también lo es, y no cuenta
    private fun Throwable.isFromStorage() =
        this is SQLException || this is IOException || (this is IllegalStateException && this !is CancellationException)

    private companion object {
        const val REOPEN_MILLIS = 5_000L
    }
}
