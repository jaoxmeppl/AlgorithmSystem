package algosystem.benchmark;

import java.util.Locale;

/** How the generated values are arranged. */
public enum Distribution {
    RANDOM, SORTED, REVERSED, FEW_UNIQUE, CLUSTERED;

    /** Name used in the API and as part of the text key. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the distribution or null */
    public static Distribution byId(String id) {
        for (Distribution distribution : values()) {
            if (distribution.id().equals(id)) {
                return distribution;
            }
        }
        return null;
    }
}
