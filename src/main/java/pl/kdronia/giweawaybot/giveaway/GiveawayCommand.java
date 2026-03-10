package pl.kdronia.giweawaybot.giveaway;

import dev.rollczi.litecommands.annotations.argument.Arg;
import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.execute.Execute;
import dev.rollczi.litecommands.jda.integration.Integration;
import dev.rollczi.litecommands.jda.visibility.Visibility;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.IntegrationType;
import net.dv8tion.jda.api.interactions.InteractionContextType;

import java.time.Duration;
import java.time.OffsetDateTime;

@Command(name = "giveaway")
@Visibility({InteractionContextType.GUILD})
@Integration({IntegrationType.GUILD_INSTALL})
public class GiveawayCommand {

    private final GiveawayService giveawayService;
    private final GiveawayHelper giveawayHelper;
    private final GiveawayScheduler giveawayScheduler;

    public GiveawayCommand(
            GiveawayService giveawayService,
            GiveawayHelper giveawayHelper,
            GiveawayScheduler giveawayScheduler
    ) {
        this.giveawayService = giveawayService;
        this.giveawayHelper = giveawayHelper;
        this.giveawayScheduler = giveawayScheduler;
    }

    @Execute(name = "create")
    void create(
            @Context SlashCommandInteractionEvent event,
            @Arg("name") String name,
            @Arg("duration") Duration duration,
            @Arg("winners") int winners
    ) {
        if (!this.isAdmin(event)) {
            event.reply("Only administrators can create giveaways.").setEphemeral(true).queue();
            return;
        }

        if (winners < 1) {
            event.reply("Winner count must be at least 1.").setEphemeral(true).queue();
            return;
        }

        if (duration.isNegative() || duration.isZero()) {
            event.reply("Duration must be greater than 0.").setEphemeral(true).queue();
            return;
        }

        OffsetDateTime endsAt = OffsetDateTime.now().plus(duration);
        String guildId = event.getGuild().getId();
        String channelId = event.getChannel().getId();

        event.reply("Creating giveaway " + name + "...").setEphemeral(true).queue();

        this.giveawayService.createGiveaway(guildId, channelId, name, winners, endsAt)
                .thenAccept(giveawayId -> {
                    this.giveawayHelper.startGiveawayMessage(giveawayId, channelId, name, winners, endsAt);
                    this.giveawayService.findById(giveawayId).thenAccept(optional ->
                            optional.ifPresent(this.giveawayScheduler::scheduleGiveaway)
                    );
                })
                .exceptionally(ex -> {
                    event.getChannel().sendMessage("Error occurred while creating the giveaway.").queue();
                    return null;
                });
    }

    @Execute(name = "list")
    void list(@Context SlashCommandInteractionEvent event) {
        if (!this.isAdmin(event)) {
            event.reply("Only administrators can view the giveaway list.").setEphemeral(true).queue();
            return;
        }

        String guildId = event.getGuild().getId();

        this.giveawayService.findActiveByGuild(guildId).thenAccept(giveaways -> {
            if (giveaways.isEmpty()) {
                event.reply("There are no active giveaways on this server.").setEphemeral(true).queue();
                return;
            }

            StringBuilder sb = new StringBuilder("Active Giveaways:\n\n");
            for (Giveaway g : giveaways) {
                sb.append("ID: ").append(g.id())
                        .append(" | Name: ").append(g.name())
                        .append(" | Winners: ").append(g.winners())
                        .append(" | Ends: <t:").append(g.endsAt().toEpochSecond()).append(":R>")
                        .append("\n");
            }
            sb.append("\nUse /giveaway end <ID> to terminate a giveaway.");

            event.reply(sb.toString()).setEphemeral(true).queue();
        }).exceptionally(ex -> {
            event.reply("Error occurred while fetching the giveaway list.").setEphemeral(true).queue();
            return null;
        });
    }

    @Execute(name = "end")
    void end(
            @Context SlashCommandInteractionEvent event,
            @Arg("giveaway") String giveawayIdStr,
            @Arg("force") boolean force
    ) {
        if (!this.isAdmin(event)) {
            event.reply("Only administrators can end giveaways.").setEphemeral(true).queue();
            return;
        }

        long giveawayId;
        try {
            giveawayId = Long.parseLong(giveawayIdStr.trim());
        } catch (NumberFormatException e) {
            event.reply("Invalid giveaway ID. Use /giveaway list to see active IDs.").setEphemeral(true).queue();
            return;
        }

        this.giveawayService.findById(giveawayId).thenAccept(optional -> {
            if (optional.isEmpty()) {
                event.reply("Giveaway with ID " + giveawayId + " was not found.").setEphemeral(true).queue();
                return;
            }

            Giveaway giveaway = optional.get();

            if (giveaway.ended()) {
                event.reply("Giveaway " + giveawayId + " has already ended.").setEphemeral(true).queue();
                return;
            }

            if (!giveaway.guildId().equals(event.getGuild().getId())) {
                event.reply("Giveaway with ID " + giveawayId + " was not found on this server.").setEphemeral(true).queue();
                return;
            }

            this.giveawayScheduler.cancelScheduled(giveawayId);

            if (force) {
                event.reply("Deleting giveaway " + giveaway.name() + " (force delete)...").setEphemeral(true).queue();
                this.giveawayHelper.forceDeleteGiveaway(giveaway);
            } else {
                event.reply("Ending giveaway " + giveaway.name() + " and picking winners...").setEphemeral(true).queue();
                this.giveawayHelper.endGiveaway(giveaway);
            }
        }).exceptionally(ex -> {
            event.reply("Error occurred while ending the giveaway.").setEphemeral(true).queue();
            return null;
        });
    }

    private boolean isAdmin(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        return member != null && member.hasPermission(Permission.ADMINISTRATOR);
    }
}