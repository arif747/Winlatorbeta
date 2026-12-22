package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WinRunnerDao {
    // Prefixes
    @Query("SELECT * FROM wine_prefixes ORDER BY updatedAt DESC")
    fun observePrefixes(): Flow<List<WinePrefixEntity>>

    @Query("SELECT COUNT(*) FROM wine_prefixes")
    suspend fun countPrefixes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrefix(prefix: WinePrefixEntity): Long

    @Update
    suspend fun updatePrefix(prefix: WinePrefixEntity)

    @Query("DELETE FROM wine_prefixes WHERE id = :id")
    suspend fun deletePrefixById(id: Long)

    // Snapshots
    @Query("SELECT * FROM prefix_snapshots ORDER BY createdAt DESC")
    fun observeAllSnapshots(): Flow<List<PrefixSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: PrefixSnapshotEntity): Long

    @Query("DELETE FROM prefix_snapshots WHERE id = :id")
    suspend fun deleteSnapshotById(id: Long)

    // Inspections
    @Query("SELECT * FROM inspection_records ORDER BY inspectedAt DESC")
    fun observeInspections(): Flow<List<InspectionRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInspection(record: InspectionRecordEntity): Long

    @Query("DELETE FROM inspection_records WHERE id = :id")
    suspend fun deleteInspectionById(id: Long)

    // Security checks
    @Query("SELECT * FROM security_checks ORDER BY sortOrder ASC")
    fun observeSecurityChecks(): Flow<List<SecurityCheckEntity>>

    @Query("SELECT COUNT(*) FROM security_checks")
    suspend fun countSecurityChecks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecurityChecks(checks: List<SecurityCheckEntity>)

    @Query("UPDATE security_checks SET isChecked = :checked WHERE id = :id")
    suspend fun setSecurityCheck(id: String, checked: Boolean)

    @Query("UPDATE security_checks SET isChecked = 0")
    suspend fun resetAllSecurityChecks()

    // Test steps
    @Query("SELECT * FROM test_steps ORDER BY stepNumber ASC")
    fun observeTestSteps(): Flow<List<TestStepEntity>>

    @Query("SELECT COUNT(*) FROM test_steps")
    suspend fun countTestSteps(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestSteps(steps: List<TestStepEntity>)

    @Query("UPDATE test_steps SET isCompleted = :completed WHERE id = :id")
    suspend fun setTestStepCompleted(id: String, completed: Boolean)

    @Query("UPDATE test_steps SET isCompleted = 0")
    suspend fun resetAllTestSteps()
}
