package com.wykh4hn.kh4nhhealthcare.data
import androidx.lifecycle.LiveData
import com.wykh4hn.kh4nhhealthcare.data.Reading

/**
 * The single place the rest of the app goes to for readings.
 * The ViewModel talks to this class, never to Room directly, so the data source
 * could change later (for example to a cloud database) without touching the screens.
 */
class ReadingRepository(private val dao: ReadingDao) {

    /** Every reading, newest first; updates by itself after any change. */
    val allReadings: LiveData<List<Reading>> = dao.getAll()

    fun observe(id: Long): LiveData<Reading?> = dao.getById(id)

    suspend fun find(id: Long): Reading? = dao.findById(id)

    suspend fun add(reading: Reading): Long = dao.insert(reading)

    suspend fun update(reading: Reading) = dao.update(reading)

    suspend fun delete(reading: Reading) = dao.delete(reading)
}