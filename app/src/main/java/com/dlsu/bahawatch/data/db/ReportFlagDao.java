package com.dlsu.bahawatch.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/** Data Access Object for community fake-report flags. */
@Dao
public interface ReportFlagDao {

    @Query("SELECT * FROM report_flags WHERE LOWER(userEmail) = LOWER(:email)")
    List<ReportFlagEntity> getFlagsForUser(String email);

    @Query("SELECT * FROM report_flags WHERE reportId = :reportId AND LOWER(userEmail) = LOWER(:email) LIMIT 1")
    ReportFlagEntity findFlag(int reportId, String email);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ReportFlagEntity flag);

    @Query("DELETE FROM report_flags WHERE reportId = :reportId")
    void deleteForReport(int reportId);
}
