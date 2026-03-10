package pl.kdronia.giweawaybot.giveaway;

import pl.kdronia.giweawaybot.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class GiveawayService implements GiveawayRepository {

    private final DatabaseManager databaseManager;

    public GiveawayService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    @Override
    public CompletableFuture<Long> createGiveaway(
            String guildId,
            String channelId,
            String name,
            int winners,
            OffsetDateTime endsAt
    ) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Connection connection = this.databaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(GiveawaySQL.CREATE_GIVEAWAY);

                statement.setString(1, guildId);
                statement.setString(2, channelId);
                statement.setString(3, name);
                statement.setInt(4, winners);
                statement.setObject(5, endsAt);

                ResultSet result = statement.executeQuery();
                result.next();

                return result.getLong("id");
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to create giveaway", exception);
            }
        });
    }

    @Override
    public CompletableFuture<Void> setMessageId(long giveawayId, String messageId) {
        return CompletableFuture.runAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.SET_MESSAGE_ID)) {

                statement.setString(1, messageId);
                statement.setLong(2, giveawayId);
                statement.executeUpdate();
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to set message ID", exception);
            }
        });
    }

    @Override
    public CompletableFuture<Optional<Giveaway>> findById(long id) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.FIND_BY_ID)) {
                statement.setLong(1, id);

                ResultSet result = statement.executeQuery();
                if (result.next()) {
                    return Optional.of(map(result));
                }

                return Optional.empty();
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to find giveaway by ID", exception);
            }
        });
    }

    @Override
    public CompletableFuture<List<Giveaway>> findAllActive() {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.FIND_ALL_ACTIVE)) {

                ResultSet result = statement.executeQuery();
                List<Giveaway> list = new ArrayList<>();

                while (result.next()) {
                    list.add(map(result));
                }

                return list;
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to find all active giveaways", exception);
            }
        });
    }


    @Override
    public CompletableFuture<List<Giveaway>> findActiveByGuild(String guildId) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.FIND_ACTIVE_BY_GUILD)) {

                statement.setString(1, guildId);
                ResultSet result = statement.executeQuery();

                List<Giveaway> list = new ArrayList<>();
                while (result.next()) {
                    list.add(map(result));
                }

                return list;
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to list giveaways", exception);
            }
        });
    }

    @Override
    public CompletableFuture<List<Giveaway>> findExpiredNotEnded() {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.FIND_EXPIRED_NOT_ENDED)) {

                ResultSet result = statement.executeQuery();
                List<Giveaway> list = new ArrayList<>();

                while (result.next()) {
                    list.add(map(result));
                }

                return list;
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to find expired giveaways", exception);
            }
        });
    }

    @Override
    public CompletableFuture<Void> markAsEnded(long giveawayId) {
        return CompletableFuture.runAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.MARK_AS_ENDED)) {

                statement.setLong(1, giveawayId);
                statement.executeUpdate();
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to mark giveaway as ended", exception);
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> addParticipant(long giveawayId, String userId) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.ADD_PARTICIPANT)) {

                statement.setLong(1, giveawayId);
                statement.setString(2, userId);
                int affected = statement.executeUpdate();
                return affected > 0;
            } catch (SQLException exception) {
                System.out.println("Failed to add participant: " + exception.getMessage());
                throw new RuntimeException("Failed to add participant", exception);
            }
        });
    }

    @Override
    public CompletableFuture<Integer> countParticipants(long giveawayId) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = this.databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement(GiveawaySQL.COUNT_PARTICIPANTS)) {

                statement.setLong(1, giveawayId);
                ResultSet result = statement.executeQuery();
                result.next();
                return result.getInt(1);
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to count participants", exception);
            }
        });
    }

    @Override
    public CompletableFuture<List<String>> pickWinners(long giveawayId) {
        return findById(giveawayId).thenCompose(optional -> {
            Giveaway giveaway = optional.orElseThrow(() -> new RuntimeException("Giveaway not found: " + giveawayId));

            return CompletableFuture.supplyAsync(() -> {
                try (Connection connection = this.databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(GiveawaySQL.PICK_WINNERS)) {

                    statement.setLong(1, giveawayId);
                    statement.setInt(2, giveaway.winners());

                    ResultSet result = statement.executeQuery();
                    List<String> winners = new ArrayList<>();

                    while (result.next()) {
                        winners.add(result.getString("user_id"));
                    }

                    return winners;
                } catch (SQLException exception) {
                    throw new RuntimeException("Failed to pick winners", exception);
                }
            });
        });
    }

    private Giveaway map(ResultSet resultSet) throws SQLException {
        return new Giveaway(
                resultSet.getLong("id"),
                resultSet.getString("guild_id"),
                resultSet.getString("channel_id"),
                resultSet.getString("message_id"),
                resultSet.getString("name"),
                resultSet.getInt("winners"),
                resultSet.getObject("ends_at", OffsetDateTime.class),
                resultSet.getBoolean("ended")
        );
    }
}