package org.hexworks.zircon.designer.desktop

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test

class FileMockupStorageTest {

    private val directory: File = Files.createTempDirectory("designer-storage-test").toFile()
    private val storage = FileMockupStorage(directory)

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun aRelativePathIsWrittenBelowTheBaseDirectory() {
        storage.write("mockup.xp", byteArrayOf(1, 2, 3))

        File(directory, "mockup.xp").readBytes().toList() shouldBe listOf<Byte>(1, 2, 3)
    }

    @Test
    fun missingDirectoriesOfThePathAreCreated() {
        storage.write("assets/buttons/ok.xp", byteArrayOf(7))

        File(directory, "assets/buttons/ok.xp").readBytes().toList() shouldBe listOf<Byte>(7)
    }

    @Test
    fun anAbsolutePathIsUsedAsItIs() {
        val elsewhere = File(directory, "elsewhere/file.xp").absolutePath

        storage.write(elsewhere, byteArrayOf(9))

        File(elsewhere).readBytes().toList() shouldBe listOf<Byte>(9)
    }

    @Test
    fun whatWasWrittenIsReadBack() {
        storage.write("nested/mockup.xp", byteArrayOf(4, 5))

        storage.read("nested/mockup.xp").toList() shouldBe listOf<Byte>(4, 5)
    }

    @Test
    fun readingAMissingFileFails() {
        shouldThrow<IOException> { storage.read("missing.xp") }
    }
}
