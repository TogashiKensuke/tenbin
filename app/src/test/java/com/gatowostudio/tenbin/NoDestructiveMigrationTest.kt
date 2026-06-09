package com.gatowostudio.tenbin

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * ADR-0003 の最重要ルール「`fallbackToDestructiveMigration` 系を使わない」を機械的に強制するガード。
 * 誰かがうっかり破壊的フォールバックを足したら（＝スキーマ不一致で全データを黙って消す経路）、
 * このテストが落ちて気づける。散文の規律をテストに落とし込み、「禁止したい当の行為」を検出する。
 */
class NoDestructiveMigrationTest {
    @Test
    fun mainSources_doNotUseDestructiveMigration() {
        val mainDir = locateMainSrc()
        val offenders =
            mainDir.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filter { it.readText().contains("fallbackToDestructiveMigration") }
                .map { it.name }
                .toList()
        assertTrue(
            "破壊的フォールバックは禁止（ADR-0003）。検出ファイル: $offenders",
            offenders.isEmpty(),
        )
    }

    /** Gradle のユニットテスト作業ディレクトリ差異を吸収して app/src/main/java を探す。 */
    private fun locateMainSrc(): File {
        val candidates =
            listOf(
                File("src/main/java"),
                File("app/src/main/java"),
                File(System.getProperty("user.dir"), "src/main/java"),
            )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("src/main/java が見つからない（作業ディレクトリ: ${System.getProperty("user.dir")}）")
    }
}
