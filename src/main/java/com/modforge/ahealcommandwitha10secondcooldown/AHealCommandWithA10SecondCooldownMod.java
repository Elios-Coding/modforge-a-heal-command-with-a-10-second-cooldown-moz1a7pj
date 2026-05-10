package com.modforge.ahealcommandwitha10secondcooldown;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.server.command.CommandManager.literal;

public class AHealCommandWithA10SecondCooldownMod implements ModInitializer {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("a-heal-command-with-a-10-second-cooldown-moz1a7pj");

    private static final long COOLDOWN_MILLIS = 10_000L;
    private static final ConcurrentHashMap<UUID, Long> LAST_HEAL_MS = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        try {
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
                    dispatcher.register(literal("heal").executes(ctx -> executeHeal(ctx.getSource()))));
        } catch (Exception e) {
            LOGGER.error("Failed to initialize /heal command", e);
        }
    }

    private static int executeHeal(ServerCommandSource source) {
        try {
            ServerPlayerEntity player = source.getPlayerOrThrow();
            UUID uuid = player.getUuid();

            long now = System.currentTimeMillis();
            Long last = LAST_HEAL_MS.get(uuid);
            if (last != null) {
                long elapsed = now - last;
                if (elapsed < COOLDOWN_MILLIS) {
                    long remainingMs = COOLDOWN_MILLIS - elapsed;
                    long remainingSec = (remainingMs + 999L) / 1000L;
                    source.sendFeedback(() -> Text.literal("You must wait " + remainingSec + "s before using /heal again."), false);
                    return 0;
                }
            }

            player.setHealth(player.getMaxHealth());

            player.getHungerManager().setFoodLevel(20);
            player.getHungerManager().setSaturationLevel(20.0f);

            LAST_HEAL_MS.put(uuid, now);

            source.sendFeedback(() -> Text.literal("Healed!"), false);
            return 1;
        } catch (Exception e) {
            LOGGER.error("Error executing /heal", e);
            try {
                source.sendFeedback(() -> Text.literal("An error occurred while executing /heal."), false);
            } catch (Exception inner) {
                LOGGER.error("Failed to send /heal error feedback", inner);
            }
            return 0;
        }
    }
}
