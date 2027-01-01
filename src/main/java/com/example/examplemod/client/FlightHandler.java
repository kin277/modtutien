package com.example.examplemod.client;

import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec2;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import org.slf4j.Logger;

import java.lang.reflect.Field;

/**
 * Cultivation flight (phi hành) handler - client-side.
 *
 * <p>Players who have reached a realm at or above {@link #FLIGHT_THRESHOLD} can fly.
 * The handler intercepts {@link MovementInputUpdateEvent} and overrides the local
 * player's {@code moveVector} so movement inputs translate to flight. Ascend/descend
 * is handled through the jump input (space ascends, crouch descends).
 *
 * <p>Design note: this overrides the client's movement vector; the resulting motion is
 * sent to the server via the normal movement packet, so it works in single-player and
 * on servers that permit the player's flight. Server-side enforcement (permission
 * checks / no-fly zones) is a later phase.
 */
 * <p>{@link MovementInputUpdateEvent} is delivered on its own dedicated event bus
 * (not the mod or forge bus), so {@link #register()} must be invoked during client setup.
 */
public final class FlightHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Realm tier at which cultivation flight becomes available (Trung Thượng group). */
    public static final int FLIGHT_THRESHOLD = 7;

    /** Flight speed (blocks per tick at full input). */
    private static final float FLIGHT_SPEED = 0.45f;

    private static final Field MOVE_VECTOR_FIELD;

    static {
        Field field = null;
        try {
            field = ClientInput.class.getDeclaredField("moveVector");
            field.setAccessible(true);
        } catch (NoSuchFieldException e) {
            LOGGER.warn("[TuTien] ClientInput.moveVector field not found; flight override disabled: {}", e.getMessage());
        }
        MOVE_VECTOR_FIELD = field;
    }

    private FlightHandler() {
    }

    /** Register the movement handler. Call once from client setup. */
    public static void register() {
        MovementInputUpdateEvent.BUS.addListener(FlightHandler::onMovementInputUpdate);
    }

    private static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (player != Minecraft.getInstance().player) {
            return;
        }
        CultivationState state = TutienRealmManager.INSTANCE.getOptional(player.getUUID()).orElse(null);
        if (state == null || state.isMortal() || state.getRealmTier() < FLIGHT_THRESHOLD) {
            return;
        }
        if (MOVE_VECTOR_FIELD == null) {
            return;
        }

        ClientInput input = event.getInput();
        Vec2 move = input.getMoveVector();
        try {
            // Compute a flight vector from the input direction, scaled by realm power.
            double speed = FLIGHT_SPEED * (0.5 + 0.5 * state.effectivePower() / 10.0);
            Vec2 flight = new Vec2((float) (move.x() * speed), (float) (move.y() * speed));

            // Ascend with jump (space), descend with crouch
            if (input.hasForwardImpulse()) {
                flight = new Vec2(flight.x(), flight.y() + speed);
            }
            if (player.isCrouching()) {
                flight = new Vec2(flight.x(), flight.y() - speed);
            }

            MOVE_VECTOR_FIELD.set(input, flight);
        } catch (IllegalAccessException e) {
            LOGGER.debug("[TuTien] Failed to override moveVector: {}", e.getMessage());
        }
    }

    /** Whether the local player can currently fly via cultivation. */
    public static boolean canFly() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        CultivationState state = TutienRealmManager.INSTANCE.getOptional(player.getUUID()).orElse(null);
        return state != null && !state.isMortal() && state.getRealmTier() >= FLIGHT_THRESHOLD;
    }
}
