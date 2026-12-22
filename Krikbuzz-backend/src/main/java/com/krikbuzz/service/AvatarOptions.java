package com.krikbuzz.service;

import java.util.Set;

/** The ready-made avatars a fan can pick. We store only the key, e.g. "helmet". */
public final class AvatarOptions {

    public static final Set<String> ALLOWED = Set.of(
            "bat", "ball", "helmet", "stumps", "gloves", "trophy", "cap", "pads"
    );

    private AvatarOptions() {
    }

    public static boolean isValid(String avatar) {
        return ALLOWED.contains(avatar);
    }
}
