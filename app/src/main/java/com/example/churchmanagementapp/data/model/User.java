package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String username;
    public String password;
    public String fullName;
    public String role;
    public Long zonalId;
    public Long woredaId;
    public Long parishId;
    public Long memberId;

    public User(String username, String password, String fullName, String role,
                Long zonalId, Long woredaId, Long parishId, Long memberId) {
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.zonalId = zonalId;
        this.woredaId = woredaId;
        this.parishId = parishId;
        this.memberId = memberId;
    }

    public UserRole getUserRole() {
        return UserRole.valueOf(role);
    }
}
