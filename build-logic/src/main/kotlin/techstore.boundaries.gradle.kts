import techstore.libraryViolation
import techstore.moduleViolation

// Límites entre módulos (docs/02 §8). La raíz lo aplica a todos los módulos.
// Solo se revisa lo que declara cada build.gradle.kts, no lo que agregan los plugins de calidad.
val declared = Regex("(.*[a-z])?(api|implementation|compileOnly|compileOnlyApi|runtimeOnly)", RegexOption.IGNORE_CASE)

configurations.matching { declared.matches(it.name) }.configureEach {
    dependencies.configureEach {
        val violation = when (this) {
            is ProjectDependency -> moduleViolation(project.path, path)
            else -> group?.let { libraryViolation(project.path, it) }
        }
        if (violation != null) throw GradleException(violation)
    }
}
