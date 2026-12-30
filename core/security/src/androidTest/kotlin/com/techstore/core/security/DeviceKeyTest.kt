package com.techstore.core.security

import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPair
import java.security.PrivateKey
import java.security.ProviderException
import java.security.Signature
import java.security.spec.InvalidKeySpecException
import java.security.spec.PKCS8EncodedKeySpec

/** La clave real de Android Keystore, que no existe fuera de un equipo. */
@RunWith(AndroidJUnit4::class)
class DeviceKeyTest {
    private val key = KeystoreDeviceKey("equipo-prueba")

    @After
    fun clean() = key.reset()

    @Test
    fun preguntarPorLaClaveNoLaCrea() {
        assertNull(key.get())
        val created = key.getOrCreate()
        assertArrayEquals(created.public.encoded, key.get()!!.public.encoded)
    }

    @Test
    fun laClaveNoSaleDelEquipo() {
        val private = key.getOrCreate().private
        assertNull(private.encoded)
        assertNull(private.format)
        assertThrows(InvalidKeySpecException::class.java) {
            KeyFactory
                .getInstance(
                    private.algorithm,
                    "AndroidKeyStore",
                ).getKeySpec(private, PKCS8EncodedKeySpec::class.java)
        }
    }

    @Test
    fun soloSirveParaFirmar() {
        val info = info(key.getOrCreate().private)
        assertEquals(KeyProperties.PURPOSE_SIGN, info.purposes)
        assertFalse(info.isUserAuthenticationRequired)
    }

    @Test
    fun esLaMismaAlVolverAAbrirLaApp() {
        val first = key.getOrCreate()
        val reopened = KeystoreDeviceKey("equipo-prueba").get()!!
        assertArrayEquals(first.public.encoded, reopened.public.encoded)
        assertTrue(verifies(first, sign(reopened.private)))
    }

    @Test
    fun alBorrarlaYaNoFirmaYLaSiguienteEsOtra() {
        val old = key.getOrCreate()
        key.reset()
        val signed =
            try {
                sign(old.private)
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: ProviderException) {
                null
            }
        assertNull(signed)
        assertFalse(old.public.encoded.contentEquals(key.getOrCreate().public.encoded))
    }

    private fun sign(private: PrivateKey): ByteArray =
        Signature.getInstance(ALGORITHM).run {
            initSign(private)
            update(TEXT)
            sign()
        }

    private fun verifies(
        pair: KeyPair,
        signature: ByteArray,
    ) = Signature.getInstance(ALGORITHM).run {
        initVerify(pair.public)
        update(TEXT)
        verify(signature)
    }

    private fun info(private: PrivateKey): KeyInfo =
        KeyFactory.getInstance(private.algorithm, "AndroidKeyStore").getKeySpec(private, KeyInfo::class.java)

    private companion object {
        const val ALGORITHM = "SHA256withECDSA"
        val TEXT = "texto".toByteArray()
    }
}
