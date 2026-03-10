package pl.kdronia.giweawaybot.giveaway;

public final class GiveawaySQL {

    private GiveawaySQL() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static final String CREATE_GIVEAWAY =
            """
            INSERT INTO giveaways (guild_id, channel_id, name, winners, ends_at)
            VALUES (?, ?, ?, ?, ?)
            RETURNING id
            """;

    public static final String SET_MESSAGE_ID =
            """
            UPDATE giveaways
            SET message_id = ?
            WHERE id = ?
            """;

    public static final String FIND_BY_MESSAGE_ID =
            """
            SELECT *
            FROM giveaways
            WHERE message_id = ?
            AND ended = FALSE
            """;

    public static final String FIND_BY_ID =
            """
            SELECT *
            FROM giveaways
            WHERE id = ?
            """;

    public static final String FIND_ALL_ACTIVE =
            """
            SELECT *
            FROM giveaways
            WHERE ended = FALSE
            ORDER BY ends_at ASC
            """;

    public static final String FIND_ACTIVE_BY_GUILD =
            """
            SELECT *
            FROM giveaways
            WHERE guild_id = ?
            AND ended = FALSE
            ORDER BY ends_at ASC
            """;

    public static final String FIND_EXPIRED_NOT_ENDED =
            """
            SELECT *
            FROM giveaways
            WHERE ends_at <= NOW()
            AND ended = FALSE
            """;

    public static final String MARK_AS_ENDED =
            """
            UPDATE giveaways
            SET ended = TRUE
            WHERE id = ?
            """;

    public static final String ADD_PARTICIPANT =
            """
            INSERT INTO giveaway_participants (giveaway_id, user_id)
            VALUES (?, ?)
            ON CONFLICT (giveaway_id, user_id) DO NOTHING
            """;

    public static final String COUNT_PARTICIPANTS =
            """
            SELECT COUNT(*)
            FROM giveaway_participants
            WHERE giveaway_id = ?
            """;

    public static final String PICK_WINNERS =
            """
            SELECT user_id
            FROM giveaway_participants
            WHERE giveaway_id = ?
            ORDER BY RANDOM()
            LIMIT ?
            """;
}