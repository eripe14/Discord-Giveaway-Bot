package pl.kdronia.giweawaybot.giveaway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.*;

public class GiveawayScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GiveawayScheduler.class);

    private final GiveawayService giveawayService;
    private final GiveawayHelper giveawayHelper;
    private final ScheduledExecutorService scheduler;

    private final Map<Long, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    public GiveawayScheduler(GiveawayService giveawayService, GiveawayHelper giveawayHelper) {
        this.giveawayService = giveawayService;
        this.giveawayHelper = giveawayHelper;
        this.scheduler = Executors.newScheduledThreadPool(2, r -> {
            Thread thread = new Thread(r, "giveaway-scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void recoverAndScheduleAll() {
        this.giveawayService.findExpiredNotEnded().thenAccept(expired -> {
            for (Giveaway giveaway : expired) {
                this.giveawayHelper.endGiveaway(giveaway);
            }
        }).exceptionally(ex -> {
            LOGGER.error("Failed to recover expired giveaways", ex);
            return null;
        });

        this.giveawayService.findAllActive().thenAccept(active -> {
            for (Giveaway giveaway : active) {
                scheduleGiveaway(giveaway);
            }
        }).exceptionally(ex -> {
            LOGGER.error("Failed to schedule active giveaways", ex);
            return null;
        });
    }

    public void scheduleGiveaway(Giveaway giveaway) {
        if (this.scheduledTasks.containsKey(giveaway.id())) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        Duration delay = Duration.between(now, giveaway.endsAt());

        if (delay.isNegative() || delay.isZero()) {
            this.giveawayHelper.endGiveaway(giveaway);
            return;
        }

        long delayMillis = delay.toMillis();
        ScheduledFuture<?> future = this.scheduler.schedule(() -> {
            try {
                this.giveawayService.findById(giveaway.id()).thenAccept(optional -> {
                    if (optional.isEmpty() || optional.get().ended()) {
                        return;
                    }

                    this.giveawayHelper.endGiveaway(optional.get());
                });
            } catch (Exception e) {
                LOGGER.error("Error in scheduled end for giveaway {}", giveaway.id(), e);
            } finally {
                this.scheduledTasks.remove(giveaway.id());
            }
        }, delayMillis, TimeUnit.MILLISECONDS);
        this.scheduledTasks.put(giveaway.id(), future);
    }

    public void cancelScheduled(long giveawayId) {
        ScheduledFuture<?> future = this.scheduledTasks.remove(giveawayId);
        if (future != null) {
            future.cancel(false);
        }
    }

    public void shutdown() {
        this.scheduler.shutdown();
        try {
            if (!this.scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                this.scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            this.scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}