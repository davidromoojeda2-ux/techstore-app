package com.techstore.detekt

import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class HardcodedTextTest {
    @ParameterizedTest
    @ValueSource(
        strings = [
            """Text("Ingresar")""",
            """Text(text = "Hola, ${'$'}name")""",
            """Text(if (ready) "Listo" else "Espera")""",
            """Icon(icon, contentDescription = "Cerrar")""",
            """Box(Modifier.semantics { contentDescription = "Cerrar" })""",
            """Column { Text("Ingresar") }""",
        ],
    )
    fun `rechaza un texto escrito en el componente`(body: String) =
        assertEquals(if ("if (" in body) 2 else 1, findings("@Composable fun Screen() { $body }"))

    @ParameterizedTest
    @ValueSource(
        strings = [
            """@Composable fun Screen() { Text(stringResource(R.string.login)) }""",
            """@Composable fun Screen() { Text("${'$'}count") }""",
            """@Composable fun Screen() { Text("—") }""",
            """@Composable fun Screen() { Box(Modifier.testTag("login")) }""",
            """@Composable fun Screen() { throw IllegalStateException("sin sesión") }""",
            """@Composable fun Screen() { AnimatedContent(state, label = "estado") }""",
            """@Preview @Composable fun ScreenPreview() { Text("Ana Torres") }""",
            """fun branch() = Branch("Miraflores")""",
        ],
    )
    fun `acepta lo que no es texto de interfaz`(code: String) = assertEquals(0, findings(code))

    private fun findings(code: String) = HardcodedText(Config.empty).lint(code, compile = false).size
}
