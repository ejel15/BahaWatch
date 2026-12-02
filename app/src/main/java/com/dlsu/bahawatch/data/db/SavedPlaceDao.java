package com.dlsu.bahawatch.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** Data Access Object for user-saved alert locations. */
@Dao
public interface SavedPlaceDao {

    @Query("SELECT * FROM saved_places WHERE LOWER(userEmail) = LOWER(:email) ORDER BY id ASC")
    List<SavedPlaceEntity> getForUser(String email);

    @Query("SELECT * FROM saved_places WHERE LOWER(userEmail) = LOWER(:email) AND alertsOn = 1")
    List<SavedPlaceEntity> getAlertEnabledForUser(String email);

    @Query("SELECT * FROM saved_places WHERE id = :id LIMIT 1")
    SavedPlaceEntity findById(int id);

    @Insert
    long insert(SavedPlaceEntity place);

    @Update
    void update(SavedPlaceEntity place);

    @Query("DELETE FROM saved_places WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT COUNT(*) FROM saved_places WHERE LOWER(userEmail) = LOWER(:email)")
    int countForUser(String email);
}
