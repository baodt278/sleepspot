package vn.local.sleepspot

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/** Lets another app read one file, whatever address it asks for, and nothing else. */
abstract class OneFile(private val name: String, private val type: String, private val file: (Context) -> File) : ContentProvider() {
    private fun there() = file(context!!)

    override fun onCreate(): Boolean = true
    override fun openFile(u: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("read only")
        return ParcelFileDescriptor.open(there(), ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun query(u: Uri, columns: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor =
        MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)).apply { addRow(arrayOf<Any>(name, there().length())) }
    override fun getType(u: Uri): String = type
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, a: Array<String>?): Int = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?): Int = 0
}
