package com.wykh4hn.kh4nhhealthcare.data
import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.wykh4hn.kh4nhhealthcare.data.Reading

/**
 * Data Access Object: every database operation the app needs (Create, Read, Update, Delete).
 * Room writes the code behind these functions at build time (KSP) and checks the SQL then,
 * so a typo in a query stops the build instead of crashing the app.
 */
@Dao
interface ReadingDao {

    /** Read: all readings, newest first. The LiveData updates itself whenever the table changes. */
    @Query("SELECT * FROM readings ORDER BY takenAt DESC")
    fun getAll(): LiveData<List<Reading>>

    /** Read: one reading for the Detail screen; becomes null once it has been deleted. */
    @Query("SELECT * FROM readings WHERE id = :id")
    fun getById(id: Long): LiveData<Reading?>

    /** Read once (not observed): used to fill in the Edit form. */
    @Query("SELECT * FROM readings WHERE id = :id")
    suspend fun findById(id: Long): Reading?

    /** Number of rows, used for a quick check in Logcat and in tests. */
    @Query("SELECT COUNT(*) FROM readings")
    suspend fun count(): Int

    /** Create: returns the id Room gave the new row. */
    @Insert
    suspend fun insert(reading: Reading): Long

    /** Update: finds the row with the same id and replaces its other columns. */
    @Update
    suspend fun update(reading: Reading)

    /** Delete: removes the row with the same id. */
    @Delete
    suspend fun delete(reading: Reading)
}