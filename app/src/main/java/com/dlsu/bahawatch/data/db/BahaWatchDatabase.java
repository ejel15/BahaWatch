package com.dlsu.bahawatch.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * Singleton Room SQLite database for BahaWatch storing users, flood reports,
 * community verification votes, and saved alert places.
 */
@Database(
        entities = {
                UserEntity.class,
                FloodReportEntity.class,
                ReportVoteEntity.class,
                SavedPlaceEntity.class
        },
        version = 1,
        exportSchema = false
)
public abstract class BahaWatchDatabase extends RoomDatabase {

    private static final String DB_NAME = "bahawatch.db";
    private static volatile BahaWatchDatabase INSTANCE;

    public abstract UserDao userDao();
    public abstract FloodReportDao floodReportDao();
    public abstract ReportVoteDao reportVoteDao();
    public abstract SavedPlaceDao savedPlaceDao();

    public static BahaWatchDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (BahaWatchDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    BahaWatchDatabase.class,
                                    DB_NAME
                            )
                            .allowMainThreadQueries()
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
