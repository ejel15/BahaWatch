package com.dlsu.bahawatch.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/** Data Access Object for community confirmation / cleared votes. */
@Dao
public interface ReportVoteDao {

    @Query("SELECT * FROM report_votes WHERE LOWER(userEmail) = LOWER(:email)")
    List<ReportVoteEntity> getVotesForUser(String email);

    @Query("SELECT * FROM report_votes WHERE reportId = :reportId AND LOWER(userEmail) = LOWER(:email) LIMIT 1")
    ReportVoteEntity findVote(int reportId, String email);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ReportVoteEntity vote);

    @Query("DELETE FROM report_votes WHERE reportId = :reportId")
    void deleteForReport(int reportId);
}
