package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Represents a member transfer request initiated by a Parish Administrator.
 * Approval is granted by the lowest-level administrator whose scope contains
 * both the source and destination parish.
 *
 * status: PENDING | APPROVED | REJECTED
 */
@Entity(tableName = "transfer_requests")
public class TransferRequest {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long memberId;
    public long fromParishId;
    public long toParishId;
    public String requestedBy;   // fullName of the requesting Parish Admin
    public String status;        // PENDING | APPROVED | REJECTED
    public long createdAt;
    public long updatedAt;

    public TransferRequest(long memberId, long fromParishId, long toParishId,
                           String requestedBy, String status, long createdAt, long updatedAt) {
        this.memberId = memberId;
        this.fromParishId = fromParishId;
        this.toParishId = toParishId;
        this.requestedBy = requestedBy;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
