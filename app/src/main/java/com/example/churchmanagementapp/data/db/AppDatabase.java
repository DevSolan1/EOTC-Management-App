package com.example.churchmanagementapp.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.churchmanagementapp.data.dao.AnnouncementDao;
import com.example.churchmanagementapp.data.dao.AttendanceDao;
import com.example.churchmanagementapp.data.dao.AuditLogDao;
import com.example.churchmanagementapp.data.dao.ChurchEventDao;
import com.example.churchmanagementapp.data.dao.MemberDao;
import com.example.churchmanagementapp.data.dao.ParishDao;
import com.example.churchmanagementapp.data.dao.TransferRequestDao;
import com.example.churchmanagementapp.data.dao.UserDao;
import com.example.churchmanagementapp.data.dao.WoredaDioceseDao;
import com.example.churchmanagementapp.data.dao.ZonalDioceseDao;
import com.example.churchmanagementapp.data.model.Announcement;
import com.example.churchmanagementapp.data.model.AnnouncementScope;
import com.example.churchmanagementapp.data.model.AttendanceRecord;
import com.example.churchmanagementapp.data.model.AuditLog;
import com.example.churchmanagementapp.data.model.ChurchEvent;
import com.example.churchmanagementapp.data.model.EventType;
import com.example.churchmanagementapp.data.model.Member;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.TransferRequest;
import com.example.churchmanagementapp.data.model.User;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.data.model.ZonalDiocese;
import com.example.churchmanagementapp.util.DateRange;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                User.class,
                ZonalDiocese.class,
                WoredaDiocese.class,
                Parish.class,
                Member.class,
                Announcement.class,
                ChurchEvent.class,
                AttendanceRecord.class,
                TransferRequest.class,
                AuditLog.class
        },
        version = 3,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;
    public static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor();

    public abstract UserDao userDao();
    public abstract ZonalDioceseDao zonalDioceseDao();
    public abstract WoredaDioceseDao woredaDioceseDao();
    public abstract ParishDao parishDao();
    public abstract MemberDao memberDao();
    public abstract AnnouncementDao announcementDao();
    public abstract ChurchEventDao churchEventDao();
    public abstract AttendanceDao attendanceDao();
    public abstract TransferRequestDao transferRequestDao();
    public abstract AuditLogDao auditLogDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "eotc_management.db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                    DB_EXECUTOR.execute(() -> {
                        if (INSTANCE.userDao().count() == 0) {
                            seed(INSTANCE);
                        }
                    });
                }
            }
        }
        return INSTANCE;
    }

    private static void seed(AppDatabase database) {
        long zone1 = database.zonalDioceseDao().insert(
                new ZonalDiocese("Addis Ababa Diocese", "+251 11 123 4567", "Addis Ababa, Ethiopia"));
        long zone2 = database.zonalDioceseDao().insert(
                new ZonalDiocese("Shewa Diocese", "+251 11 234 5678", "Debre Berhan, Shewa"));

        long woreda1 = database.woredaDioceseDao().insert(
                new WoredaDiocese("Lideta Woreda", zone1, "+251 11 345 6789"));
        long woreda2 = database.woredaDioceseDao().insert(
                new WoredaDiocese("Bole Woreda", zone1, "+251 11 456 7890"));
        long woreda3 = database.woredaDioceseDao().insert(
                new WoredaDiocese("Debre Berhan Woreda", zone2, "+251 11 567 8901"));

        long parish1 = database.parishDao().insert(
                new Parish("St. George Parish", "Lideta, Addis Ababa", "Abba Teklehaymanot", woreda1));
        long parish2 = database.parishDao().insert(
                new Parish("Holy Trinity Parish", "Bole, Addis Ababa", "Abba Gebremariam", woreda2));
        long parish3 = database.parishDao().insert(
                new Parish("Debre Berhan Selassie Parish", "Debre Berhan", "Abba Yohannes", woreda3));

        long member1 = database.memberDao().insert(new Member(
                "Abebe Kebede", "Gebre Michael", "MALE", "1990-05-12",
                "+251911000001", "Lideta", parish1, "FAM-001"));
        long member2 = database.memberDao().insert(new Member(
                "Tigist Hailu", "Mariam", "FEMALE", "1995-08-21",
                "+251911000002", "Lideta", parish1, "FAM-001"));
        database.memberDao().insert(new Member(
                "Dawit Alemu", "Teklehaimanot", "MALE", "1988-01-03",
                "+251911000003", "Bole", parish2, null));
        database.memberDao().insert(new Member(
                "Hanna Getachew", "Kidane Mehret", "FEMALE", "2000-11-15",
                "+251911000004", "Debre Berhan", parish3, "FAM-010"));

        database.userDao().insert(new User(
                "synod", "synod123", "Holy Synod Admin",
                UserRole.HOLY_SYNOD_ADMIN.name(), null, null, null, null));
        database.userDao().insert(new User(
                "zonal", "zonal123", "Addis Ababa Zonal Admin",
                UserRole.ZONAL_ADMIN.name(), zone1, null, null, null));
        database.userDao().insert(new User(
                "woreda", "woreda123", "Lideta Woreda Admin",
                UserRole.WOREDA_ADMIN.name(), zone1, woreda1, null, null));
        database.userDao().insert(new User(
                "parish", "parish123", "St. George Parish Admin",
                UserRole.PARISH_ADMIN.name(), zone1, woreda1, parish1, null));
        database.userDao().insert(new User(
                "member", "member123", "Abebe Kebede",
                UserRole.CHURCH_MEMBER.name(), zone1, woreda1, parish1, member1));

        long now = System.currentTimeMillis();
        database.announcementDao().insert(new Announcement(
                "Great Lent Fasting Notice",
                "The Holy Synod announces the beginning of the Great Lent fasting period. All faithful are encouraged to observe with prayer and repentance.",
                AnnouncementScope.NATIONAL.name(), null, null, null, "Holy Synod Admin", now));
        database.announcementDao().insert(new Announcement(
                "Zonal Clergy Meeting",
                "All parish priests in Addis Ababa Diocese are invited to a clergy meeting this Saturday.",
                AnnouncementScope.ZONAL.name(), zone1, null, null, "Addis Ababa Zonal Admin", now - 3600000));
        database.announcementDao().insert(new Announcement(
                "Parish Feast Celebration",
                "St. George feast celebration will be held at the parish this Sunday after liturgy.",
                AnnouncementScope.PARISH.name(), zone1, woreda1, parish1, "St. George Parish Admin", now - 7200000));

        String today = DateRange.today();
        long sunday = database.churchEventDao().insert(new ChurchEvent(
                "Sunday Divine Liturgy",
                EventType.SUNDAY_SERVICE.name(),
                today,
                "St. George Parish, Lideta",
                "Weekly Sunday service and Holy Communion.",
                zone1, woreda1, parish1, "St. George Parish Admin"));
        database.churchEventDao().insert(new ChurchEvent(
                "Timket Holy Day",
                EventType.HOLY_DAY.name(),
                today,
                "Jan Meda, Addis Ababa",
                "Epiphany celebration of the baptism of Christ.",
                zone1, null, null, "Addis Ababa Zonal Admin"));
        database.churchEventDao().insert(new ChurchEvent(
                "Clergy Training Program",
                EventType.TRAINING.name(),
                today,
                "Lideta Woreda Office",
                "Liturgical training for parish clergy and deacons.",
                zone1, woreda1, null, "Lideta Woreda Admin"));
        database.churchEventDao().insert(new ChurchEvent(
                "Youth Mezmur Night",
                EventType.YOUTH_EVENT.name(),
                today,
                "St. George Parish Hall",
                "Youth choir practice and fellowship.",
                zone1, woreda1, parish1, "St. George Parish Admin"));
        database.churchEventDao().insert(new ChurchEvent(
                "Parish Council Meeting",
                EventType.PARISH_MEETING.name(),
                today,
                "St. George Parish Office",
                "Monthly parish administration meeting.",
                zone1, woreda1, parish1, "St. George Parish Admin"));
        database.churchEventDao().insert(new ChurchEvent(
                "National Clergy Conference",
                EventType.CONFERENCE.name(),
                today,
                "Holy Trinity Cathedral",
                "Holy Synod conference for diocesan representatives.",
                null, null, null, "Holy Synod Admin"));

        database.attendanceDao().insertAll(Arrays.asList(
                new AttendanceRecord(sunday, member1, true, now),
                new AttendanceRecord(sunday, member2, true, now)
        ));
    }
}
