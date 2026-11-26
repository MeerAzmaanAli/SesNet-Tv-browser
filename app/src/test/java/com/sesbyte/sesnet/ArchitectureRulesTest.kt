package com.sesbyte.sesnet

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Architectural import and file rule verification test (Section 4.4, NFR-M1).
 *
 * Rules:
 * - domain: Pure Kotlin with zero android.* imports and zero imports from ui, browser, data, input, platform, app.
 * - data: Depends on domain only. Never imports ui, browser, input.
 * - browser: Depends on domain and platform. Never imports ui.
 * - input: Android view/key types only. Never imports ui or data.
 * - All Kotlin source files under 300 lines.
 */
class ArchitectureRulesTest {

    private val sourceRoot = locateSourceRoot()

    @Test
    fun domainPackage_hasNoAndroidImports() {
        val domainDir = File(sourceRoot, "domain")
        if (!domainDir.exists()) return

        val violations = mutableListOf<String>()
        domainDir.walkTopDown()
            .filter { it.extension == "kt" }
            .forEach { file ->
                file.useLines { lines ->
                    lines.forEachIndexed { index, line ->
                        val trimmed = line.trim()
                        if (trimmed.startsWith("import android.") || trimmed.startsWith("import androidx.")) {
                            violations.add("${file.name}:${index + 1}: $trimmed")
                        }
                    }
                }
            }

        assertTrue(
            "Domain package must have zero android.* and androidx.* imports:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun domainPackage_hasNoOuterLayerImports() {
        val domainDir = File(sourceRoot, "domain")
        if (!domainDir.exists()) return

        val forbiddenPrefixes = listOf(
            "import com.sesbyte.sesnet.ui",
            "import com.sesbyte.sesnet.browser",
            "import com.sesbyte.sesnet.data",
            "import com.sesbyte.sesnet.input",
            "import com.sesbyte.sesnet.platform",
            "import com.sesbyte.sesnet.app"
        )

        val violations = checkForbiddenImports(domainDir, forbiddenPrefixes)
        assertTrue(
            "Domain package must not import from outer layers:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun dataPackage_neverImportsUiBrowserInput() {
        val dataDir = File(sourceRoot, "data")
        if (!dataDir.exists()) return

        val forbiddenPrefixes = listOf(
            "import com.sesbyte.sesnet.ui",
            "import com.sesbyte.sesnet.browser",
            "import com.sesbyte.sesnet.input"
        )

        val violations = checkForbiddenImports(dataDir, forbiddenPrefixes)
        assertTrue(
            "Data package must not import ui, browser, or input:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun browserPackage_neverImportsUi() {
        val browserDir = File(sourceRoot, "browser")
        if (!browserDir.exists()) return

        val forbiddenPrefixes = listOf(
            "import com.sesbyte.sesnet.ui"
        )

        val violations = checkForbiddenImports(browserDir, forbiddenPrefixes)
        assertTrue(
            "Browser package must not import ui:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun inputPackage_neverImportsUiOrData() {
        val inputDir = File(sourceRoot, "input")
        if (!inputDir.exists()) return

        val forbiddenPrefixes = listOf(
            "import com.sesbyte.sesnet.ui",
            "import com.sesbyte.sesnet.data"
        )

        val violations = checkForbiddenImports(inputDir, forbiddenPrefixes)
        assertTrue(
            "Input package must not import ui or data:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun allSourceFiles_under300Lines() {
        val violations = mutableListOf<String>()
        sourceRoot.walkTopDown()
            .filter { it.extension == "kt" }
            .forEach { file ->
                val lineCount = file.readLines().size
                if (lineCount > 300) {
                    violations.add("${file.relativeTo(sourceRoot).path}: $lineCount lines (max allowed 300)")
                }
            }

        assertTrue(
            "Files must stay under 300 lines (Section 4.4, NFR-M1):\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    private fun checkForbiddenImports(dir: File, forbiddenPrefixes: List<String>): List<String> {
        val violations = mutableListOf<String>()
        dir.walkTopDown()
            .filter { it.extension == "kt" }
            .forEach { file ->
                file.useLines { lines ->
                    lines.forEachIndexed { index, line ->
                        val trimmed = line.trim()
                        if (forbiddenPrefixes.any { trimmed.startsWith(it) }) {
                            violations.add("${file.name}:${index + 1}: $trimmed")
                        }
                    }
                }
            }
        return violations
    }

    private fun locateSourceRoot(): File {
        val candidates = listOf(
            File("app/src/main/java/com/sesbyte/sesnet"),
            File("../app/src/main/java/com/sesbyte/sesnet"),
            File("src/main/java/com/sesbyte/sesnet")
        )
        return candidates.firstOrNull { it.exists() }
            ?: fail("Could not find source root directory: tested ${candidates.map { it.absolutePath }}") as File
    }
}
