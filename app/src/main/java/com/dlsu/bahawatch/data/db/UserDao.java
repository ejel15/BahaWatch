package com.dlsu.bahawatch.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

/** Data Access Object for local user accounts. */
@Dao
public interface UserDao {

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    UserEntity findByEmail(String email);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(UserEntity user);

    @Query("SELECT COUNT(*) FROM users")
    int count();
}
