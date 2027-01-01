package com.example.examplemod.core;

import com.google.common.collect.ImmutableList;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;

/**
 * A cultivation realm (cảnh giới) of the TuTien mod's 36-realm progression
 * (đa vũ trụ - multiverse), split into 6 groups (Hạ / Trung / Thượng / Dị / Cấm / Tối cao).
 *
 * <p>Each realm defines:
 * <ul>
 *   <li>{@code tier} - global ordinal 1..36, used for power suppression across tiers</li>
 *   <li>{@code group} - one of the 6 groups</li>
 *   <li>{@code powerMultiplier} - base qi (vực) power multiplier</li>
 *   <li>{@code subTiers} - inner subdivisions (tiểu cảnh), e.g. entry / middle / late / perfect</li>
 *   <li>{@code suppression} - how strongly this realm suppresses lower realms</li>
 * </ul>
 */
public record TutienRealm(int tier, Group group, String name, String displayNameVN,
                          double powerMultiplier, double suppression, List<String> subTiers) {

    public enum Group {
        HA_THUONG("Hạ Thượng", 1),
        TRUNG_THUONG("Trung Thượng", 1),
        THUONG_THUONG("Thượng Thượng", 1),
        DI_THUONG("Dị Thượng", 2),
        CAM_THUONG("Cấm Thượng", 3),
        TOI_CAO("Tối Cao", 4);

        private final String label;
        private final int suppressionGroup;

        Group(String label, int suppressionGroup) {
            this.label = label;
            this.suppressionGroup = suppressionGroup;
        }

        public String label() {
            return label;
        }

        /** How many suppression-tier steps this group sits above lower groups. */
        public int suppressionGroup() {
            return suppressionGroup;
        }
    }

    /** A sub-tier (tiểu cảnh) progress checkpoint inside a realm, e.g. "Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh". */
    public enum SubTier {
        ENTRY(0, 0.25),
        MID(1, 0.50),
        LATE(2, 0.75),
        PERFECT(3, 1.00);

        private final int index;
        private final double progress;

        SubTier(int index, double progress) {
            this.index = index;
            this.progress = progress;
        }

        public int index() {
            return index;
        }

        public double progress() {
            return progress;
        }

        public static SubTier of(int index) {
            SubTier[] values = values();
            if (index < 0 || index >= values.length) {
                throw new IllegalArgumentException("Invalid sub-tier index: " + index);
            }
            return values[index];
        }

        public static Optional<SubTier> byName(String name) {
            for (SubTier st : values()) {
                if (st.name().equalsIgnoreCase(name)) {
                    return Optional.of(st);
                }
            }
            return Optional.empty();
        }
    }

    // ---- The 36 realms of the multiverse. Order = progression. ----
    private static final ImmutableList<TutienRealm> ALL = buildAll();

    private static ImmutableList<TutienRealm> buildAll() {
        List<TutienRealm> realms = new java.util.ArrayList<>(36);
        realms.add(new TutienRealm(1, Group.HA_THUONG, "Cửu Biên", "Cửu Biên Cảnh", 1.0, 0.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(2, Group.HA_THUONG, "Tụ Khí", "Tụ Khí Cảnh", 1.2, 0.1,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(3, Group.HA_THUONG, "Thông Linh", "Thông Linh Cảnh", 1.4, 0.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(4, Group.HA_THUONG, "Linh Hóa", "Linh Hóa Cảnh", 1.6, 0.3,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(5, Group.HA_THUONG, "Hóa Tinh", "Hóa Tinh Cảnh", 1.9, 0.4,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(6, Group.HA_THUONG, "Ngưng Tụ", "Ngưng Tụ Cảnh", 2.2, 0.5,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));

        realms.add(new TutienRealm(7, Group.TRUNG_THUONG, "Trúc Cơ", "Trúc Cơ Cảnh", 2.7, 0.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(8, Group.TRUNG_THUONG, "Kim Đan", "Kim Đan Cảnh", 3.2, 0.7,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(9, Group.TRUNG_THUONG, "Ngưng Đan", "Ngưng Đan Cảnh", 3.8, 0.8,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(10, Group.TRUNG_THUONG, "Hóa Tinh Đan", "Hóa Tinh Đan Cảnh", 4.5, 1.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(11, Group.TRUNG_THUONG, "Phi Tinh", "Phi Tinh Cảnh", 5.3, 1.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(12, Group.TRUNG_THUONG, "Lăng Void", "Lăng Void Cảnh", 6.2, 1.4,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));

        realms.add(new TutienRealm(13, Group.THUONG_THUONG, "Hóa Thần", "Hóa Thần Cảnh", 7.4, 1.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(14, Group.THUONG_THUONG, "Thần Hóa", "Thần Hóa Cảnh", 8.7, 1.8,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(15, Group.THUONG_THUONG, "Thần Thông", "Thần Thông Cảnh", 10.2, 2.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(16, Group.THUONG_THUONG, "Hóa Pháp", "Hóa Pháp Cảnh", 12.0, 2.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(17, Group.THUONG_THUONG, "Pháp Thân", "Pháp Thân Cảnh", 14.2, 2.4,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(18, Group.THUONG_THUONG, "Thiên Tôn", "Thiên Tôn Cảnh", 16.8, 2.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));

        realms.add(new TutienRealm(19, Group.DI_THUONG, "Dị Thiên", "Dị Thiên Cảnh", 19.8, 3.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(20, Group.DI_THUONG, "Phá Vũ Trụ", "Phá Vũ Trụ Cảnh", 23.2, 3.4,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(21, Group.DI_THUONG, "Dị Vực", "Dị Vực Cảnh", 27.3, 3.8,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(22, Group.DI_THUONG, "Hư Vực", "Hư Vực Cảnh", 32.1, 4.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(23, Group.DI_THUONG, "Vô Cực", "Vô Cực Cảnh", 37.6, 4.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(24, Group.DI_THUONG, "Vũ Trụ Chi Tâm", "Vũ Trụ Chi Tâm Cảnh", 44.0, 5.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));

        realms.add(new TutienRealm(25, Group.CAM_THUONG, "Cấm Vực", "Cấm Vực Cảnh", 51.5, 5.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(26, Group.CAM_THUONG, "Cấm Phá", "Cấm Phá Cảnh", 60.4, 6.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(27, Group.CAM_THUONG, "Vô Chung", "Vô Chung Cảnh", 70.8, 6.8,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(28, Group.CAM_THUONG, "Hủy Đạo", "Hủy Đạo Cảnh", 82.9, 7.4,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(29, Group.CAM_THUONG, "Đạo Tổ", "Đạo Tổ Cảnh", 96.7, 8.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(30, Group.CAM_THUONG, "Vô Thượng Cấm", "Vô Thượng Cấm Cảnh", 113.0, 8.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));

        realms.add(new TutienRealm(31, Group.TOI_CAO, "Vô Cực Tổ", "Vô Cực Tổ Cảnh", 133.0, 9.4,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(32, Group.TOI_CAO, "Vũ Trụ Tôn", "Vũ Trụ Tôn Cảnh", 157.0, 10.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(33, Group.TOI_CAO, "Đa Vũ Trụ Tổ", "Đa Vũ Trụ Tổ Cảnh", 185.0, 11.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(34, Group.TOI_CAO, "Đạo Tổ Tôn", "Đạo Tổ Tôn Cảnh", 218.0, 12.0,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(35, Group.TOI_CAO, "Vô Tẫn", "Vô Tẫn Cảnh", 258.0, 13.2,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));
        realms.add(new TutienRealm(36, Group.TOI_CAO, "Tôn Tầng", "Tôn Tầng Cảnh", 310.0, 14.6,
                List.of("Nhập cảnh", "Hóa cảnh", "Đỉnh cảnh")));

        // Validate: tiers must be unique and contiguous 1..36
        java.util.Set<Integer> tiers = new java.util.HashSet<>();
        for (TutienRealm r : realms) {
            if (tiers.contains(r.tier())) {
                throw new IllegalStateException("Duplicate realm tier: " + r.tier());
            }
            tiers.add(r.tier());
        }
        for (int i = 1; i <= 36; i++) {
            if (!tiers.contains(i)) {
                throw new IllegalStateException("Missing realm tier: " + i);
            }
        }
        return ImmutableList.copyOf(realms);
    }

    private static final java.util.Map<Integer, TutienRealm> BY_TIER =
            ALL.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(TutienRealm::tier, r -> r));

    public static final TutienRealm FIRST = ALL.get(0);
    public static final TutienRealm LAST = ALL.get(ALL.size() - 1);

    public static ImmutableList<TutienRealm> all() {
        return ALL;
    }

    public static Optional<TutienRealm> byTier(int tier) {
        return Optional.ofNullable(BY_TIER.get(tier));
    }

    public static Optional<TutienRealm> byName(String name) {
        return ALL.stream().filter(r -> r.name().equalsIgnoreCase(name)).findFirst();
    }

    /** Next realm in progression, or empty when already at the top. */
    public Optional<TutienRealm> next() {
        return tier() >= ALL.size() ? Optional.empty() : Optional.of(ALL.get(tier()));
    }

    /** Previous realm in progression (downward regression), or empty when at the bottom. */
    public Optional<TutienRealm> previous() {
        return tier() <= 1 ? Optional.empty() : Optional.of(ALL.get(tier() - 2));
    }

    /** The realm a player must reach before this one becomes available for breakthrough. */
    public Optional<TutienRealm> prerequisite() {
        return previous();
    }

    /** Suppression factor applied by this realm against {@code other}: 1.0 = no suppression. */
    public double suppressionAgainst(TutienRealm other) {
        if (other.tier() >= tier()) {
            return 1.0;
        }
        double gap = tier() - other.tier();
        double fromGap = 1.0 - Math.min(0.95, 0.04 * gap);
        double fromGroup = other.group().suppressionGroup() < group().suppressionGroup()
                ? Math.min(0.95, 0.06 * (group().suppressionGroup() - other.group().suppressionGroup()))
                : 0.0;
        return Math.max(0.05, 1.0 - (fromGap + fromGroup) * suppression / 14.6);
    }

    /**
     * Effective power of a cultivator at this realm with a given sub-tier progress (0..1 across the realm).
     */
    public double effectivePower(double subProgress) {
        return powerMultiplier * (0.5 + 0.5 * Math.max(0.0, Math.min(1.0, subProgress)));
    }

    public Component display() {
        return Component.literal(displayNameVN + " · " + group.label());
    }
}
