package com.pubnub.api.integration.datasync;

import org.apache.commons.lang3.RandomStringUtils;

/**
 * Custom DataSync classes provisioned by {@code scripts/datasync/create-classes.sh}, plus the instance-id helper. The
 * {@code Jvm} / {@code jvm-} prefixes mark this repo's (Java + Kotlin) classes and rows on the DataSync keyset shared
 * with other SDKs. Keep the class names in sync with {@code CLASS_PREFIX} in the script.
 */
public final class DataSyncTestClasses {
    /** Generic entity, used for both sides of every relationship. No custom props. */
    public static final String NODE = "JvmTestNode";

    /** Entity: username (full), email (simple, admin-only projection), status, signupDate (date). */
    public static final String USER = "JvmTestUser";

    /** SubKey subclass of the built-in User v1; adds email (simple). */
    public static final String SUB_USER = "JvmTestSubUser";

    /** SubKey subclass of the built-in Channel v1; adds topic (simple). */
    public static final String SUB_CHANNEL = "JvmTestSubChannel";

    /** MANY_TO_MANY relationship, NODE &lt;-&gt; NODE; status (full), secret (simple, admin-only projection). */
    public static final String FRIENDSHIP = "JvmTestFriendship";

    /** ONE_TO_ONE relationship, NODE &lt;-&gt; NODE; only exists to make DS-0801 reachable. */
    public static final String OWNERSHIP = "JvmTestOwnership";

    /** Prefix of every instance id this repo creates on the shared DataSync keyset. */
    public static final String DS_ID_PREFIX = "jvm-";

    private DataSyncTestClasses() {
    }

    /**
     * A unique instance id {@code jvm-<kind>-<random>}. The {@code jvm-} prefix marks rows this repo creates on the
     * DataSync keyset shared with other SDKs; it is the only marker on built-in User / Channel / Membership rows.
     */
    public static String dsId(String kind) {
        return DS_ID_PREFIX + kind + "-" + RandomStringUtils.random(8, "abcdefgh");
    }
}
