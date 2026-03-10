package pl.kdronia.giweawaybot.giveaway;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface GiveawayRepository {

    CompletableFuture<Long> createGiveaway(
            String guildId,
            String channelId,
            String name,
            int winners,
            OffsetDateTime endsAt
    );

    CompletableFuture<Void> setMessageId(long giveawayId, String messageId);

    CompletableFuture<Optional<Giveaway>> findById(long id);

    CompletableFuture<List<Giveaway>> findAllActive();

    CompletableFuture<List<Giveaway>> findActiveByGuild(String guildId);

    CompletableFuture<List<Giveaway>> findExpiredNotEnded();

    CompletableFuture<Void> markAsEnded(long giveawayId);

    CompletableFuture<Boolean> addParticipant(long giveawayId, String userId);

    CompletableFuture<Integer> countParticipants(long giveawayId);

    CompletableFuture<List<String>> pickWinners(long giveawayId);

}