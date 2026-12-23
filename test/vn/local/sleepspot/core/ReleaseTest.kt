package vn.local.sleepspot.core

import vn.local.sleepspot.*

class ReleaseTest {
    fun versionsAreComparedNumberByNumber() {
        yes(Release.newer("2.3", "2.2.2"))
        yes(Release.newer("2.10", "2.9"))
        yes(Release.newer("2.2.1", "2.2"))
        yes(Release.newer("3", "2.9.9"))
        no(Release.newer("2.2", "2.2.0"))
        no(Release.newer("2.2.2", "2.3"))
    }
    fun oddVersionsNeverLookNewer() {
        no(Release.newer("", "2.2"))
        no(Release.newer("abc", "2.2"))
        no(Release.newer("99999999999", "2.2"))
        no(Release.newer("2.3-beta", "2.3"))
    }
    fun theLatestVersionIsReadFromTheAddress() {
        same("2.4", Release.tag("https://github.com/a/b/releases/tag/v2.4")); same("2.10.1", Release.tag("/a/b/releases/tag/2.10.1?x=1"))
        same("", Release.tag("https://github.com/a/b/releases")); same("", Release.tag(null)); same("", Release.tag("https://github.com/login"))
    }
    fun notesInTheRightLanguageWithoutMarkdown() {
        val body = "## Mới\r\n- Một **điều** `mới`\r\n\r\n---\r\n\r\n## New\r\n- One thing\r\n"
        same("Mới\n• Một điều mới", Release.notes(body, "vi"))
        same("New\n• One thing", Release.notes(body, "en")); same("New\n• One thing", Release.notes(body, "fr"))
        same("Chỉ một thứ tiếng", Release.notes("Chỉ một thứ tiếng", "en"))
    }
    fun damagedDownloadsAreCaught() {
        val abc = "abc".toByteArray()
        val sum = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        yes(Release.intact("sha256:$sum", abc))
        yes(Release.intact("sha256:${sum.uppercase()}", abc))
        no(Release.intact("sha256:$sum", "abd".toByteArray()))
        no(Release.intact("sha256:", abc))
        yes(Release.intact("", abc))         // no digest: the signing key check is still ahead
    }
}
