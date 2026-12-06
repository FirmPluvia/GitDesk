package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class GitSha1HasherTest {

    @Test
    fun `computeBlobSha1 matches standard git hash-object`() {
        val tmp = File.createTempFile("gitdesk_sha_test", ".txt")
        try {
            tmp.writeText("hello world\n", Charsets.UTF_8)
            val hasher = GitSha1Hasher()
            // `printf 'hello world\n' | git hash-object --stdin` == 3b18e512dba79e4c8300dd08aeb37f8e728b8dad
            assertEquals("3b18e512dba79e4c8300dd08aeb37f8e728b8dad", hasher.computeBlobSha1(tmp))
        } finally {
            tmp.delete()
        }
    }
}
