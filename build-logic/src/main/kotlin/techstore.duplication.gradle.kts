import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import techstore.catalog

// Duplicación de todo el Kotlin de la app, como en el backend (RNF-24)
plugins { base }

val cpd = configurations.create("cpd")

dependencies {
    cpd(catalog.findLibrary("pmd-cli").get())
    cpd(catalog.findLibrary("pmd-kotlin").get())
}

val sources = fileTree(rootDir) {
    include("app/src/*/kotlin/**/*.kt", "core/*/src/*/kotlin/**/*.kt", "feature/*/src/*/kotlin/**/*.kt")
    exclude("**/src/test*/**", "**/src/androidTest*/**")
}

val cpdReport = tasks.register<JavaExec>("cpdReport") {
    val list = layout.buildDirectory.file("tmp/cpd/files.txt")
    val report = layout.buildDirectory.file("reports/cpd/cpd.xml")
    val input = files(sources)
    inputs.files(input).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(report)
    classpath = cpd
    mainClass = "net.sourceforge.pmd.cli.PmdCli"
    args(
        "cpd", "--language", "kotlin", "--minimum-tokens", "100", "--format", "xml",
        "--file-list", list.get().asFile.path, "--report-file", report.get().asFile.path, "--no-fail-on-violation",
    )
    doFirst { list.get().asFile.apply { parentFile.mkdirs() }.writeText(input.joinToString("\n") { it.path }) }
}

val cpdVerification = tasks.register("cpdVerification") {
    group = "verification"
    description = "Falla si más del 3 % del código está duplicado"
    val report = files(cpdReport)
    inputs.files(report)
    doLast {
        val root = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(report.singleFile).documentElement
        fun Element.all(name: String) = getElementsByTagNameNS("*", name).let { n -> (0 until n.length).map { n.item(it) as Element } }
        val files = root.all("file")
        val total = files.filter { it.hasAttribute("totalNumberOfTokens") }.sumOf { it.getAttribute("totalNumberOfTokens").toInt() }
        // Un tramo repetido en varias duplicaciones cuenta una sola vez
        val repeated = files.filter { it.hasAttribute("begintoken") }
            .flatMap { it.getAttribute("begintoken").toInt()..it.getAttribute("endtoken").toInt() }.toSet().size
        check(total > 0) { "CPD no leyó ningún archivo" }
        val percentage = 100.0 * repeated / total
        logger.lifecycle("Duplicación: %.1f %%".format(percentage))
        check(percentage <= 3.0) { "Duplicación de %.1f %%, el máximo es 3 %%. Detalle: ${report.singleFile}".format(percentage) }
    }
}

tasks.check { dependsOn(cpdVerification) }
