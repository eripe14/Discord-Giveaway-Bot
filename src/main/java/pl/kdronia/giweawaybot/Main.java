package pl.kdronia.giweawaybot;

import dev.rollczi.litecommands.jda.LiteJDAFactory;
import io.github.cdimascio.dotenv.Dotenv;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.kdronia.giweawaybot.database.DatabaseManager;
import pl.kdronia.giweawaybot.giveaway.*;

import java.sql.Connection;
import java.sql.Statement;
import java.util.Objects;

public class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws InterruptedException {
        Dotenv dotenv = Dotenv.load();

        String databaseUrl = dotenv.get("DB_URL");
        String databaseUser = dotenv.get("DB_USER");
        String databasePassword = dotenv.get("DB_PASSWORD");

        DatabaseManager.init(databaseUrl, databaseUser, databasePassword);
        LOGGER.info("Database connected!");

        runSchema(DatabaseManager.getInstance());

        GiveawayService giveawayService = new GiveawayService(DatabaseManager.getInstance());

        JDA jda = JDABuilder.createDefault(dotenv.get("BOT_TOKEN"))
                .enableIntents(GatewayIntent.GUILD_MESSAGES)
                .build()
                .awaitReady();

        GiveawayHelper giveawayHelper = new GiveawayHelper(giveawayService, jda);
        GiveawayScheduler giveawayScheduler = new GiveawayScheduler(giveawayService, giveawayHelper);

        jda.addEventListener(new GiveawayButtonListener(giveawayService, giveawayHelper));

        LiteJDAFactory.builder(jda)
                .settings(settings -> settings.guilds("1480208117546356746"))
                .commands(
                        new GiveawayCommand(giveawayService, giveawayHelper, giveawayScheduler)
                )
                .build();

        giveawayScheduler.recoverAndScheduleAll();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Shutting down...");

            giveawayScheduler.shutdown();
            DatabaseManager.getInstance().close();
            jda.shutdown();
        }));
    }

    private static void runSchema(DatabaseManager databaseManager) {
        try (Connection connection = databaseManager.getConnection(); Statement stmt = connection.createStatement()) {
            String schema = new String(
                    Objects.requireNonNull(Main.class.getResourceAsStream("/schema.sql")).readAllBytes()
            );
            stmt.execute(schema);
            LOGGER.info("Schema applied");
        } catch (Exception e) {
            throw new RuntimeException("Failed to apply schema", e);
        }
    }
}