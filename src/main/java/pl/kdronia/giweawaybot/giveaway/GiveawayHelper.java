package pl.kdronia.giweawaybot.giveaway;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;

import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;


public class GiveawayHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(GiveawayHelper.class);
    public static final String BUTTON_ID_PREFIX = "giveaway_enter:";

    private final GiveawayService giveawayService;
    private final JDA jda;

    public GiveawayHelper(GiveawayService giveawayService, JDA jda) {
        this.giveawayService = giveawayService;
        this.jda = jda;
    }

    public void startGiveawayMessage(long giveawayId, String channelId, String name, int winners, OffsetDateTime endsAt) {
        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) {
            LOGGER.error("Channel {} not found for giveaway {}", channelId, giveawayId);
            return;
        }

        String buttonId = BUTTON_ID_PREFIX + giveawayId;
        var message = new MessageCreateBuilder()
                .setEmbeds(buildGiveawayEmbed(name, winners, endsAt, 0, false))
                .setComponents(ActionRow.of(Button.primary(buttonId, "Enter (" + 0 + ")")))
                .build();

        channel.sendMessage(message).queue(sent ->
                giveawayService.setMessageId(giveawayId, sent.getId())
                        .exceptionally(ex -> {
                            LOGGER.error("Failed to save message_id for giveaway {}", giveawayId, ex);
                            return null;
                        })
        );
    }

    public void endGiveaway(Giveaway giveaway) {
        giveawayService.markAsEnded(giveaway.id())
                .thenCompose(v -> giveawayService.pickWinners(giveaway.id()))
                .thenAccept(winners -> {
                    announceWinners(giveaway, winners);
                    disableButton(giveaway);
                })
                .exceptionally(ex -> {
                    LOGGER.error("Failed to end giveaway {}", giveaway.id(), ex);
                    return null;
                });
    }

    public void forceDeleteGiveaway(Giveaway giveaway) {
        giveawayService.markAsEnded(giveaway.id())
                .thenRun(() -> {
                    if (giveaway.messageId() == null) return;
                    TextChannel channel = jda.getTextChannelById(giveaway.channelId());
                    if (channel == null) return;

                    channel.deleteMessageById(giveaway.messageId()).queue(
                            success -> LOGGER.info("Force deleted message {}", giveaway.messageId()),
                            error -> LOGGER.warn("Could not delete message: {}", error.getMessage())
                    );
                });
    }

    public void updateParticipantCount(Giveaway giveaway) {
        if (giveaway.messageId() == null) return;

        giveawayService.countParticipants(giveaway.id()).thenAccept(count -> {
            TextChannel channel = jda.getTextChannelById(giveaway.channelId());
            if (channel == null) return;

            String buttonId = BUTTON_ID_PREFIX + giveaway.id();
            var edited = new MessageEditBuilder()
                    .setEmbeds(buildGiveawayEmbed(giveaway.name(), giveaway.winners(), giveaway.endsAt(), count, false))
                    .setComponents(ActionRow.of(Button.primary(buttonId, "Enter (" + count + ")")))
                    .build();

            channel.editMessageById(giveaway.messageId(), edited).queue(null,
                    err -> LOGGER.warn("Failed to update message {}: {}", giveaway.messageId(), err.getMessage()));
        });
    }

    private void announceWinners(Giveaway giveaway, List<String> winnerIds) {
        TextChannel channel = jda.getTextChannelById(giveaway.channelId());
        if (channel == null || giveaway.messageId() == null) return;

        EmbedBuilder eb = new EmbedBuilder()
                .setTitle("GIVEAWAY ENDED")
                .setColor(Color.GRAY)
                .addField("Prize", giveaway.name(), false);

        String description;
        if (winnerIds.isEmpty()) {
            description = "No participants joined the giveaway. No winners selected.";
        } else {
            description = "Winners: " + winnerIds.stream()
                    .map(id -> "<@" + id + ">")
                    .collect(Collectors.joining(", "));
        }
        eb.setDescription(description);

        MessageEmbed embed = eb.build();
        channel.retrieveMessageById(giveaway.messageId()).queue(
                original -> original.replyEmbeds(embed).queue(null, err -> channel.sendMessageEmbeds(embed).queue()),
                err -> channel.sendMessageEmbeds(embed).queue()
        );
    }

    private void disableButton(Giveaway giveaway) {
        TextChannel channel = jda.getTextChannelById(giveaway.channelId());
        if (channel == null || giveaway.messageId() == null) return;

        giveawayService.countParticipants(giveaway.id()).thenAccept(count -> {
            var edited = new MessageEditBuilder()
                    .setEmbeds(buildGiveawayEmbed(giveaway.name(), giveaway.winners(), giveaway.endsAt(), count, true))
                    .setComponents(ActionRow.of(Button.secondary("disabled", "Ended (" + count + ")").asDisabled()))
                    .build();

            channel.editMessageById(giveaway.messageId(), edited).queue();
        });
    }

    private MessageEmbed buildGiveawayEmbed(String name, int winners, OffsetDateTime endsAt, int entries, boolean ended) {
        EmbedBuilder eb = new EmbedBuilder();
        eb.setTitle("GIVEAWAY");
        eb.setColor(ended ? Color.GRAY : Color.BLUE);

        eb.addField("Prize", name, false);
        eb.addField("Winners count", String.valueOf(winners), true);
        eb.addField("Participants", String.valueOf(entries), true);

        if (ended) {
            eb.setDescription("Status: Finished");
            eb.setTimestamp(null);
        } else {
            eb.setDescription("Click the button below to join");
            eb.addField("Ends", "<t:" + endsAt.toEpochSecond() + ":R>", false);
            eb.setFooter("Ends at");
            eb.setTimestamp(endsAt);
        }

        return eb.build();
    }
}