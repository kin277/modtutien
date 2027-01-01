package com.example.examplemod.core;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The set of available body constitutions (thể chất) and lookup helpers.
 *
 * <p>Bodies are ordered roughly by progression strength. The default {@link #PHAM_NHAN}
 * (mortal body) is what every new cultivator starts with and has neutral bonuses; the
 * cultivator learns a stronger body once they meet its tier + enlightenment requirements.
 */
public final class BodyTypes {

    private BodyTypes() {
    }

    /** Mortal body: neutral bonuses, no requirements. The starting constitution. */
    public static final BodyType PHAM_NHAN = new BodyType(
            "pham_nhan", "Phàm Nhân", "Phàm Nhân Thể",
            "Thân thể phàm tục, không có thiên phú đặc biệt.",
            0, 0.0,
            1.0, 0.0, 0.0);

    /** Spirit body: faster cultivation, the first step beyond mortal. */
    public static final BodyType LINH_THE = new BodyType(
            "linh_the", "Linh Thể", "Linh Thể",
            "Thân thể hòa hợp với thiên địa linh khí, tốc độ tu luyện tăng.",
            5, 0.15,
            1.0, 0.5, 0.0);

    /** Sword body: sharp power, bonus damage output. */
    public static final BodyType KIEM_THE = new BodyType(
            "kiem_the", "Kiếm Thể", "Kiếm Thể",
            "Tâm thể như kiếm, khí lộng phong厉, tăng sức công kích.",
            10, 0.30,
            1.25, 0.0, 0.0);

    /** War body: tough, damage reduction. */
    public static final BodyType CHIEN_THE = new BodyType(
            "chien_the", "Chiến Thể", "Chiến Thể",
            "Thân thể cường tráng, kiên cố, giảm sát thương nhận vào.",
            14, 0.45,
            1.0, 0.1, 0.20);

    /** Spirit-merging body: balanced, boosts both cultivation and power. */
    public static final BodyType THAN_THE = new BodyType(
            "than_the", "Thần Thể", "Thần Thể",
            "Thân thể đã vượt phàm, đồng thời tăng tu luyện và lực chiến.",
            18, 0.60,
            1.15, 0.35, 0.10);

    /** Void body: the pinnacle, broad boost across all axes. */
    public static final BodyType HUU_VOC_THE = new BodyType(
            "huu_voc_the", "Hư Vực Thể", "Hư Vực Thể",
            "Thân thể hòa hợp với hư vô, toàn diện tăng cường lực, tu luyện và phòng thủ.",
            24, 0.80,
            1.40, 0.50, 0.15);

    private static final List<BodyType> ALL = List.of(
            PHAM_NHAN,
            LINH_THE,
            KIEM_THE,
            CHIEN_THE,
            THAN_THE,
            HUU_VOC_THE
    );

    private static final Map<String, BodyType> BY_ID = ALL.stream()
            .collect(Collectors.toUnmodifiableMap(BodyType::id, b -> b));

    /** All body types, in progression order. */
    public static List<BodyType> all() {
        return ALL;
    }

    /** Look up a body type by id (e.g. {@code "linh_the"}). */
    public static Optional<BodyType> byId(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    /** Look up a body type by display name (Vietnamese), case-insensitive. */
    public static Optional<BodyType> byName(String name) {
        return ALL.stream()
                .filter(b -> b.displayNameVN().equalsIgnoreCase(name)
                        || b.name().equalsIgnoreCase(name)
                        || b.id().equalsIgnoreCase(name))
                .findFirst();
    }

    /**
     * Body types a cultivator at the given tier/enlightenment currently meets the
     * requirements for (excluding the body they already have).
     */
    public static List<BodyType> unlockable(int realmTier, double enlightenment, String currentBodyId) {
        return ALL.stream()
                .filter(b -> !b.id().equals(currentBodyId))
                .filter(b -> b.isUnlocked(realmTier, enlightenment))
                .toList();
    }
}
