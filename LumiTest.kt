package io.github.aedev.flow.data.update

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.LegacyImport
import org.junit.Test

class LumiTest {
    @Test fun upgrade() {
        assertThat(AppVersions.isNewer("v2.0.0", "1.0.0")).isTrue()
        assertThat(AppVersions.isNewer("v2.0.0", "2.0.0")).isFalse()
        val apk = GitHubAsset("LumiTube.apk", "https://github.com/vickvam/Projek-Lumi/releases/download/v2.0.0/LumiTube.apk", 500L)
        assertThat(selectApk(listOf(GitHubAsset("notes.txt"), apk), listOf("arm64-v8a"))).isEqualTo(apk)
    }
    @Test fun importV1() {
        val id = "Aa0_--aB123"
        assertThat(LegacyImport.parse("https://m.youtube.com/watch?v=$id", "")?.title).isEqualTo(id)
        assertThat(LegacyImport.parse("https://m.youtube.com/shorts/$id", "A")?.isShort).isTrue()
        assertThat(LegacyImport.parse("https://m.youtube.com/shorts/123", "A")).isNull()
        assertThat(LegacyImport.parse("https://example.com/watch?v=$id", "A")).isNull()
    }
}
