package techstore

import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource


class ModuleBoundariesTest {
    @ParameterizedTest
    @CsvSource(
        ":feature:session, :core:data",
        ":feature:session, :core:network",
        ":feature:session, :core:database",
        ":feature:session, :core:security",
        ":feature:session, :core:voice",
        ":feature:session, :feature:pos",
        ":feature:session, :app",
        ":core:domain, :core:data",
        ":core:designsystem, :core:network",
        ":core:data, :feature:session",
        ":core:data, :app",
    )
    fun `rechaza la dependencia`(from: String, to: String) = assertNotNull(moduleViolation(from, to))

    @ParameterizedTest
    @CsvSource(
        ":feature:session, :core:domain",
        ":feature:session, :core:designsystem",
        ":feature:pos, :core:voice",
        ":feature:session, :feature:session",
        ":core:designsystem, :core:domain",
        ":core:data, :core:network",
        ":app, :core:data",
        ":app, :feature:session",
    )
    fun `permite la dependencia`(from: String, to: String) = assertNull(moduleViolation(from, to))

    @ParameterizedTest
    @CsvSource("androidx.core", "com.google.android.material", "com.android.tools")
    fun `el dominio no usa Android`(group: String) = assertNotNull(libraryViolation(":core:domain", group))

    @Test
    fun `el dominio usa corrutinas y los demas modulos usan Android`() {
        assertNull(libraryViolation(":core:domain", "org.jetbrains.kotlinx"))
        assertNull(libraryViolation(":core:data", "androidx.core"))
    }

    @ParameterizedTest
    @CsvSource("implementation", "testImplementation")
    fun `el plugin hace fallar el build`(configuration: String) {
        val root = ProjectBuilder.builder().withName("root").build()
        val core = ProjectBuilder.builder().withName("core").withParent(root).build()
        val data = ProjectBuilder.builder().withName("data").withParent(core).build()
        val features = ProjectBuilder.builder().withName("feature").withParent(root).build()
        val session = ProjectBuilder.builder().withName("session").withParent(features).build()
        session.pluginManager.apply("java-library")
        session.pluginManager.apply("techstore.boundaries")

        val error = assertThrows<Exception> {
            session.dependencies.add(configuration, data)
            session.configurations.getByName(configuration).dependencies.size
        }

        assertTrue(generateSequence<Throwable>(error) { it.cause }.any { ":core:data" in it.message.orEmpty() })
    }
}
