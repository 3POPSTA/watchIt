package com.popsta.watchit.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.popsta.watchit.data.local.dao.CustomListDao
import com.popsta.watchit.data.local.dao.DownloadDao
import com.popsta.watchit.data.local.dao.HiddenTitleDao
import com.popsta.watchit.data.local.dao.ReminderDao
import com.popsta.watchit.data.local.dao.TitleRatingDao
import com.popsta.watchit.data.local.dao.WatchLaterDao
import com.popsta.watchit.data.local.dao.IdMappingDao
import com.popsta.watchit.data.local.dao.LocalMediaDao
import com.popsta.watchit.data.local.dao.ProfileDao
import com.popsta.watchit.data.local.dao.WatchProgressDao
import com.popsta.watchit.data.local.entity.CustomListEntity
import com.popsta.watchit.data.local.entity.CustomListItemEntity
import com.popsta.watchit.data.local.entity.DownloadEntity
import com.popsta.watchit.data.local.entity.HiddenTitleEntity
import com.popsta.watchit.data.local.entity.IdMappingEntity
import com.popsta.watchit.data.local.entity.LocalMediaEntity
import com.popsta.watchit.data.local.entity.ProfileEntity
import com.popsta.watchit.data.local.entity.ReminderEntity
import com.popsta.watchit.data.local.entity.TitleRatingEntity
import com.popsta.watchit.data.local.entity.WatchLaterEntity
import com.popsta.watchit.data.local.entity.WatchProgressEntity

@Database(
    entities = [
        WatchLaterEntity::class,
        DownloadEntity::class,
        IdMappingEntity::class,
        WatchProgressEntity::class,
        HiddenTitleEntity::class,
        CustomListEntity::class,
        CustomListItemEntity::class,
        ProfileEntity::class,
        ReminderEntity::class,
        TitleRatingEntity::class,
        LocalMediaEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchLaterDao(): WatchLaterDao
    abstract fun downloadDao(): DownloadDao
    abstract fun idMappingDao(): IdMappingDao
    abstract fun watchProgressDao(): WatchProgressDao
    abstract fun hiddenTitleDao(): HiddenTitleDao
    abstract fun customListDao(): CustomListDao
    abstract fun profileDao(): ProfileDao
    abstract fun reminderDao(): ReminderDao
    abstract fun ratingDao(): TitleRatingDao
    abstract fun localMediaDao(): LocalMediaDao
}
