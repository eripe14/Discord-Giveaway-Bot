package pl.kdronia.giweawaybot.giveaway;

import java.time.OffsetDateTime;

public record Giveaway(
        long id,
        String guildId,
        String channelId,
        String messageId,
        String name,
        int winners,
        OffsetDateTime endsAt,
        boolean ended
) {}