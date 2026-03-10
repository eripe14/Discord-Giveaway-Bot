package pl.kdronia.giweawaybot.giveaway;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GiveawayButtonListener extends ListenerAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(GiveawayButtonListener.class);

    private final GiveawayService giveawayService;
    private final GiveawayHelper giveawayHelper;

    public GiveawayButtonListener(GiveawayService giveawayService, GiveawayHelper giveawayHelper) {
        this.giveawayService = giveawayService;
        this.giveawayHelper = giveawayHelper;
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        String buttonId = event.getComponentId();

        if (!buttonId.startsWith(GiveawayHelper.BUTTON_ID_PREFIX)) {
            return;
        }

        long giveawayId;
        try {
            giveawayId = Long.parseLong(buttonId.substring(GiveawayHelper.BUTTON_ID_PREFIX.length()));
        } catch (NumberFormatException exception) {
            LOGGER.warn("Invalid button ID format: {}", buttonId);
            return;
        }

        String userId = event.getUser().getId();
        this.giveawayService.findById(giveawayId).thenCompose(optional -> {
            if (optional.isEmpty() || optional.get().ended()) {
                event.reply("  This giveaway has already ended!").setEphemeral(true).queue();
                return java.util.concurrent.CompletableFuture.completedFuture(null);
            }

            Giveaway giveaway = optional.get();

            return this.giveawayService.addParticipant(giveawayId, userId).thenAccept(added -> {
                if (!added) {
                    event.reply("  You have already entered this giveaway!").setEphemeral(true).queue();
                    return;
                }

                event.reply("  You enter giveaway, **" + giveaway.name() + "**! Good luck!").setEphemeral(true).queue();
                this.giveawayHelper.updateParticipantCount(giveaway);
            });
        }).exceptionally(exception -> {
            LOGGER.error(String.valueOf(exception));
            event.reply("  Error occurred. Please try again later. " + exception.getMessage()).setEphemeral(true).queue();
            return null;
        });
    }
}