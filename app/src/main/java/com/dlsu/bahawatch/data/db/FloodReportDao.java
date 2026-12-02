package com.dlsu.bahawatch.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** Data Access Object for crowdsourced flood reports. */
@Dao
public interface FloodReportDao {

    @Query("SELECT * FROM flood_reports ORDER BY postedAt DESC")
    List<FloodReportEntity> getAllOrderedNewest();

    @Query("SELECT * FROM flood_reports WHERE LOWER(reporterEmail) = LOWER(:email) ORDER BY postedAt DESC")
    List<FloodReportEntity> getByReporter(String email);

    @Query("SELECT * FROM flood_reports WHERE id = :id LIMIT 1")
    FloodReportEntity findById(int id);

    @Insert
    long insert(FloodReportEntity report);

    @Update
    void update(FloodReportEntity report);

    @Query("DELETE FROM flood_reports WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT COUNT(*) FROM flood_reports")
    int count();
}
