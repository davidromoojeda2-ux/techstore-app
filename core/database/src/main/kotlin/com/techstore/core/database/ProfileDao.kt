package com.techstore.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProfileDao {
    /** Los datos de [sub], o nada si los guardados son de otra persona. Las sucursales, en el orden en que llegaron. */
    @Query("SELECT * FROM profile LEFT JOIN branch ON 1 = 1 WHERE sub = :sub ORDER BY branch.rowid")
    abstract fun observe(sub: String): Flow<Map<ProfileEntity, List<BranchEntity>>>

    @Query("SELECT access FROM profile WHERE sub = :sub")
    abstract suspend fun accessOf(sub: String): String?

    @Transaction
    open suspend fun replace(
        profile: ProfileEntity,
        branches: List<BranchEntity>,
    ) {
        clear()
        insert(profile)
        insert(branches)
    }

    @Transaction
    open suspend fun clear() {
        deleteBranches()
        deleteProfile()
    }

    /** Borra lo guardado si es de otra persona. */
    @Transaction
    open suspend fun keepOnly(sub: String) {
        deleteBranchesUnlessOf(sub)
        deleteProfileUnlessOf(sub)
    }

    @Insert
    protected abstract suspend fun insert(profile: ProfileEntity)

    @Insert
    protected abstract suspend fun insert(branches: List<BranchEntity>)

    @Query("DELETE FROM profile")
    protected abstract suspend fun deleteProfile()

    @Query("DELETE FROM branch WHERE NOT EXISTS (SELECT 1 FROM profile WHERE sub = :sub)")
    protected abstract suspend fun deleteBranchesUnlessOf(sub: String)

    @Query("DELETE FROM profile WHERE sub <> :sub")
    protected abstract suspend fun deleteProfileUnlessOf(sub: String)

    @Query("DELETE FROM branch")
    protected abstract suspend fun deleteBranches()
}
