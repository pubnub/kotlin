package com.pubnub.internal.java.endpoints.datasync.user;

import com.pubnub.api.Endpoint;
import com.pubnub.api.PubNub;
import com.pubnub.api.endpoints.remoteaction.ExtendedRemoteAction;
import com.pubnub.api.endpoints.remoteaction.MappingRemoteAction;
import com.pubnub.api.java.endpoints.datasync.user.SetUser;
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncClassLevel;
import com.pubnub.api.java.models.consumer.datasync.user.PNDataSyncSetUserResult;
import com.pubnub.api.java.models.consumer.datasync.user.PNDataSyncUserConverter;
import com.pubnub.internal.java.endpoints.DelegatingEndpoint;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

@Accessors(chain = true, fluent = true)
public class SetUserImpl
        extends DelegatingEndpoint<com.pubnub.api.models.consumer.datasync.user.PNDataSyncSetUserResult, PNDataSyncSetUserResult>
        implements SetUser {

    private final String userId;
    private final int classVersion;

    @Setter
    @Nullable
    private String status;

    @Setter
    @Nullable
    private Map<String, Object> payload;

    @Setter
    @Nullable
    private String ifMatch;

    @Setter
    @Nullable
    private String className;

    @Setter
    @Nullable
    private PNDataSyncClassLevel classLevel;

    public SetUserImpl(String userId, int classVersion, final PubNub pubnubInstance) {
        super(pubnubInstance);
        this.userId = userId;
        this.classVersion = classVersion;
    }

    @NotNull
    @Override
    protected ExtendedRemoteAction<PNDataSyncSetUserResult> mapResult(
            @NotNull ExtendedRemoteAction<com.pubnub.api.models.consumer.datasync.user.PNDataSyncSetUserResult> action) {
        return new MappingRemoteAction<>(action, result ->
                new PNDataSyncSetUserResult(
                        result.getStatus(),
                        PNDataSyncUserConverter.from(result.getData())
                )
        );
    }

    @Override
    @NotNull
    protected Endpoint<com.pubnub.api.models.consumer.datasync.user.PNDataSyncSetUserResult> createRemoteAction() {
        return pubnub.getDataSync().setUser(
                userId,
                classVersion,
                status,
                payload,
                ifMatch,
                className,
                classLevel == null ? null : com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel.valueOf(classLevel.name())
        );
    }
}
