package com.techstore.core.data.session

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.techstore.core.data.device.DeviceModule
import com.techstore.core.data.profile.ProfileServer
import com.techstore.core.database.ProfileEntity
import com.techstore.core.domain.device.DeviceAnswer
import com.techstore.core.domain.session.RefreshMyProfile
import com.techstore.core.domain.session.RefreshResult
import com.techstore.core.domain.session.SessionState
import com.techstore.core.domain.session.SignInResult
import com.techstore.core.network.generated.apis.DevicesApi
import com.techstore.core.network.generated.apis.MeApi
import com.techstore.core.network.generated.apis.MyAccountApi
import com.techstore.core.network.generated.models.AccountChanges
import com.techstore.core.network.generated.models.DeviceRegistration
import com.techstore.core.network.generated.models.DeviceUse
import com.techstore.core.network.generated.models.MyDevice
import com.techstore.core.network.generated.models.MyMobileAccount
import com.techstore.core.network.generated.models.MyProfile
import com.techstore.core.security.SessionTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.util.Base64
import java.util.UUID

/** Solo corre en un equipo: usa Android Keystore, SQLCipher y los archivos de verdad. */
@RunWith(AndroidJUnit4::class)
class SignOutTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val tokens = SessionModule.tokens(context)
    private val clock = SessionModule.clock(context)
    private val database = SessionModule.database(context)
    private var remote: suspend (SessionTokens) -> Unit = {}
    private val sessions =
        DeviceSessionRepository(
            tokens,
            clock,
            database,
            { SignInResult.SignedIn },
            { remote(it) },
            CoroutineScope(Dispatchers.IO),
        )

    /** Los archivos de la app que guardan algo de la persona. */
    private fun files() =
        listOf(context.noBackupFilesDir, context.getDatabasePath("x").parentFile!!)
            .flatMap { it.listFiles().orEmpty().toList() }
            .map(File::getName)
            .filter { name -> FILES.any(name::startsWith) }

    private fun hasDatabaseKey() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.containsAlias("base")

    @Before
    fun signIn() {
        enter("ana")
        runBlocking { database.use { it().replace(ProfileEntity("ana", "1", "Ana Torres", 1), emptyList()) } }
        assertTrue(files().containsAll(FILES))
        assertTrue(hasDatabaseKey())
    }

    @After
    fun clean() = runBlocking { sessions.signOut() }

    private fun enter(sub: String) {
        val claims = Base64.getUrlEncoder().encodeToString("""{"sub":"$sub"}""".toByteArray())
        clock.start()
        tokens.save(SessionTokens("e30.$claims.firma", "renovacion", 0, "https://ejemplo", "identidad"))
    }

    private fun assertNothingLeft() {
        assertEquals(emptyList<String>(), files())
        assertTrue(!hasDatabaseKey())
        assertNull(SessionModule.tokens(context).read())
    }

    @Test
    fun h1E14AlCerrarNoQuedaBaseTokenNiClave() {
        runBlocking { sessions.signOut() }
        assertNothingLeft()
    }

    @Test
    fun h1E15SinConexionTampoco() {
        remote = { awaitCancellation() }
        runBlocking { sessions.signOut() }
        assertNothingLeft()
    }

    @Test
    fun h1E20SinAccesoSeBorraTodo() {
        val denied = """{"type":"about:blank","title":"x","status":403,"code":"NO_ACCESS","traceId":"4bf92f35"}"""
        val api =
            object : MeApi {
                override suspend fun getMyMobileProfile(): Response<MyProfile> =
                    Response.error(403, denied.toResponseBody("application/json".toMediaType()))
            }
        val profiles = SessionModule.profiles(ProfileServer(api, NoAccount), tokens, database)
        assertEquals(RefreshResult.NoAccess, runBlocking { RefreshMyProfile(profiles, sessions)() })
        assertNothingLeft()
    }

    @Test
    fun alCambiarDePersonaNoQuedaNadaDeLaAnterior() {
        runBlocking { sessions.forget() }
        enter("luis")
        val api =
            object : MeApi {
                override suspend fun getMyMobileProfile(): Response<MyProfile> = throw IOException("sin conexión")
            }
        val profiles = SessionModule.profiles(ProfileServer(api, NoAccount), tokens, database)
        runBlocking {
            assertNull(profiles.saved.first())
            assertTrue(database.use { it().observe("ana") }.first().isEmpty())
        }
    }

    @Test
    fun h1E17LaSesionSigueAlVolverAAbrirLaApp() {
        assertEquals(SessionState.SignedIn, runBlocking { sessions.state.first() })
        assertNotNull(SessionModule.tokens(context).read())
        assertTrue(!SessionModule.clock(context).isOver())
    }

    @Test
    fun cu08E17ElEquipoSigueRegistradoAlCerrarYAlVencer() {
        val key = DeviceModule.key()
        val devices = DeviceModule.devices(context, ApprovedDevice, key)
        try {
            val answer = runBlocking { devices.check() }
            val public = key.getOrCreate().public.encoded
            runBlocking {
                sessions.forget()
                sessions.signOut()
            }
            assertNothingLeft()
            // Como al abrir la app otra vez
            val saved = runBlocking { DeviceModule.devices(context, ApprovedDevice, DeviceModule.key()).saved() }
            assertEquals(answer, DeviceAnswer.Registered(saved!!))
            assertArrayEquals(
                public,
                DeviceModule
                    .key()
                    .get()!!
                    .public.encoded,
            )
        } finally {
            key.reset()
            File(context.noBackupFilesDir, "equipo").delete()
        }
    }

    private object NoAccount : MyAccountApi {
        override suspend fun getMyMobileAccount(): Response<MyMobileAccount> = throw IOException("sin conexión")

        override suspend fun settleMyMobileAccountChanges(): Response<AccountChanges> =
            throw IOException("sin conexión")
    }

    private object ApprovedDevice : DevicesApi {
        private val device =
            MyDevice(UUID.randomUUID(), "Caja 1", "Centro", DeviceUse.CAJA, MyDevice.Status.ACTIVE, words = null)

        override suspend fun getMyDevice(): Response<MyDevice> = Response.success(device)

        override suspend fun registerDevice(deviceRegistration: DeviceRegistration): Response<MyDevice> =
            Response.success(device)
    }

    private companion object {
        val FILES = listOf("sesion", "marcas", "clave", "techstore.db")
    }
}
