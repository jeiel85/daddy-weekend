package com.jeiel85.daddyweekend.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * 앱 전용 내부 저장소(filesDir/photos)에 있는 사진 파일을 다룬다.
 *
 * - 쓰기는 같은 폴더의 임시 파일에 끝까지 쓴 뒤 이름을 바꿔, 중간에 실패해도 잘린 사진이 기록에 연결되지 않게 한다.
 */
class PhotoFileStore(private val directory: File) {

    private fun ensureDirectory() {
        if (!directory.isDirectory && !directory.mkdirs() && !directory.isDirectory) {
            throw IOException("사진 폴더를 만들 수 없습니다: ${directory.absolutePath}")
        }
    }

    private fun newPhotoFile(): File =
        File(directory, "photo_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")

    /** 스트림을 끝까지 읽어 사진 파일로 저장한다. 실패하면 부분 파일을 남기지 않고 IOException을 던진다. */
    fun importStream(input: InputStream): File {
        ensureDirectory()
        val temp = File(directory, "$TEMP_PREFIX${UUID.randomUUID()}$TEMP_SUFFIX")
        try {
            temp.outputStream().use { output -> input.copyTo(output) }
            if (temp.length() == 0L) throw IOException("빈 이미지입니다.")
            return commit(temp)
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    private fun commit(temp: File): File {
        val dest = newPhotoFile()
        if (!temp.renameTo(dest)) {
            throw IOException("사진 파일 이름을 바꾸지 못했습니다: ${dest.name}")
        }
        return dest
    }

    fun file(name: String): File = File(directory, name)

    /**
     * 기록에 없는 사진 파일을 지운다. 골랐다가 저장하지 않았거나 다른 사진으로 바꾸면 남는다.
     * [before]보다 나중에 생긴 것은 아직 적는 중이거나 되돌릴 수 있어 둔다. 지운 개수를 돌려준다.
     */
    fun deleteUnused(used: Set<String>, before: Long = Long.MAX_VALUE): Int =
        directory.listFiles { f -> f.isFile && f.name.endsWith(".jpg") && f.name !in used && f.lastModified() < before }?.count { it.delete() } ?: 0

    /** 폴더 안의 사진을 모두 지운다. 모두 지웠으면 true. */
    fun deleteAll(): Boolean = !directory.exists() || directory.deleteRecursively()

    /** 앱이 가져오기 중간에 죽어 남은 임시 파일을 지운다. 지운 개수를 돌려준다. */
    fun cleanupTempFiles(): Int {
        val temps = directory.listFiles { f ->
            f.isFile && f.name.startsWith(TEMP_PREFIX) && f.name.endsWith(TEMP_SUFFIX)
        } ?: return 0
        return temps.count { it.delete() }
    }

    companion object {
        private const val TEMP_PREFIX = ".pending_"
        private const val TEMP_SUFFIX = ".tmp"
    }
}
