package com.dlsu.bahawatch.data.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity storing registered BahaWatch accounts with salted SHA-256 password hashes.
 */
@Entity(tableName = "users")
public class UserEntity {

    @PrimaryKey
    @NonNull
    public String email;

    @NonNull
    public String fullName;

    @NonNull
    public String passwordHash;

    @NonNull
    public String passwordSalt;

    public long createdAt;

    public UserEntity(@NonNull String email, @NonNull String fullName,
                      @NonNull String passwordHash, @NonNull String passwordSalt, long createdAt) {
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.createdAt = createdAt;
    }
}
