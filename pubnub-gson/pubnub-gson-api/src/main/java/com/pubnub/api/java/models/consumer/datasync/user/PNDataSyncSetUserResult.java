package com.pubnub.api.java.models.consumer.datasync.user;

import com.pubnub.api.java.models.consumer.objects_api.EntityEnvelope;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Result of {@code DataSync.setUser}.
 * <p>
 * {@code getStatus()} is the HTTP status code of the final attempt: 201 when the user was created, 200 when it was
 * replaced. With a retry configuration that covers DataSync, a create whose response was lost can be retried and
 * report 200; use {@code createUser} (HTTP 409 on duplicate) when you need exactly-once creation detection.
 * Likewise, with {@code ifMatch(eTag)} a replace whose response was lost is retried with the now-stale eTag and
 * fails with 412 even though it was applied; re-read the user before treating 412 as a concurrent change.
 */
@Getter
@NoArgsConstructor
@ToString
public class PNDataSyncSetUserResult extends EntityEnvelope<PNDataSyncUser> {
    public PNDataSyncSetUserResult(int status, PNDataSyncUser data) {
        this.status = status;
        this.data = data;
    }
}
