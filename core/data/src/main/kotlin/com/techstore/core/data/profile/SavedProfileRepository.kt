package com.techstore.core.data.profile

import android.database.SQLException
import com.techstore.core.database.BranchEntity
import com.techstore.core.database.ProfileDao
import com.techstore.core.database.ProfileEntity
import com.techstore.core.database.TechstoreDatabase
import com.techstore.core.domain.session.Branch
import com.techstore.core.domain.session.MyProfile
import com.techstore.core.domain.session.ProfileRepository
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SavedProfile
import com.techstore.core.security.TokenStore
import dagger.Lazy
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
import com.techstore.core.network.generated.models.MyProfile as ProfileDto

/**
 * El perfil, siempre desde la base del equipo. Cada fila guarda de quién es (`sub`): solo la ve esa persona.
 *
 * La base se abre al usarla, fuera del hilo principal.
 */
internal class SavedProfileRepository(
    private val server: ProfileServer,
    private val tokens: TokenStore,
    private val database: Lazy<TechstoreDatabase>,
    private val now: () -> Instant,
) : ProfileRepository {
    override val saved: Flow<SavedProfile?> =
        flow {
            val sub = tokens.read()?.subject
            emitAll(if (sub == null) flowOf(null) else profiles().observe(sub).map(::read))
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
                    // Si mientras tanto ingresó otra persona, estos datos ya no son de quien tiene la sesión
                    val current = tokens.read()?.subject
                    if (sub != null && sub == current && store { save(sub, fetched.value) }) {
                        RefreshResult.Updated
                    } else {
                        RefreshResult.Failed(code = null)
                    }
                }

                is Fetched.Nothing -> {
                    if (fetched.reason == RefreshResult.NoAccess) store { clear() }
                    fetched.reason
                }
            }
        }

    private fun profiles() = database.get().profiles()

    /** False si el equipo no pudo guardar, por ejemplo por falta de espacio. */
    private suspend fun store(action: suspend ProfileDao.() -> Unit): Boolean =
        try {
            profiles().action()
            true
        } catch (_: SQLException) {
            false
        } catch (_: IOException) {
            false
        }

    private suspend fun ProfileDao.save(
        sub: String,
        profile: ProfileDto,
    ) = replace(
        ProfileEntity(sub, profile.userId.toString(), profile.displayName, now().toEpochMilli()),
        profile.branches.map { BranchEntity(it.id.toString(), it.name) },
    )

    private fun read(rows: Map<ProfileEntity, List<BranchEntity>>): SavedProfile? =
        rows.entries.firstOrNull()?.let { (profile, branches) ->
            SavedProfile(
                MyProfile(profile.displayName, branches.map { Branch(it.id, it.name) }),
                Instant.ofEpochMilli(profile.updatedAt),
            )
        }

    private fun Throwable.isFromStorage() = this is SQLException || this is IOException

    private companion object {
        const val REOPEN_MILLIS = 5_000L
    }
}
