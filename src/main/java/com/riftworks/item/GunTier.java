package com.riftworks.item;

/**
 * Три класса разломников. Цвет задаётся в RGB и используется и для частиц, и для рендера портала.
 */
public enum GunTier {

    /** Янтарный разломник — жёлтые порталы, короткая дистанция, долгая перезарядка. */
    AMBER("amber", 0xFFC83A, 48.0D, 40, 2400, false),

    /** Изумрудный разломник — зелёные порталы, середнячок. */
    VERDANT("verdant", 0x4CE04C, 64.0D, 30, 3600, true),

    /** Разломник Префекта — зелёный, дальнобойный, почти без перезарядки, порталы живут очень долго. */
    PRIME("prime", 0x6CFF8A, 96.0D, 10, 12000, true);

    private final String id;
    private final int color;
    private final double range;
    private final int cooldownTicks;
    private final int portalLifetime;
    private final boolean crossDimension;

    GunTier(String id, int color, double range, int cooldownTicks, int portalLifetime, boolean crossDimension) {
        this.id = id;
        this.color = color;
        this.range = range;
        this.cooldownTicks = cooldownTicks;
        this.portalLifetime = portalLifetime;
        this.crossDimension = crossDimension;
    }

    public String getId() {
        return this.id;
    }

    public int getColor() {
        return this.color;
    }

    public double getRange() {
        return this.range;
    }

    public int getCooldownTicks() {
        return this.cooldownTicks;
    }

    public int getPortalLifetime() {
        return this.portalLifetime;
    }

    /** Янтарный умеет открывать портал только в своём измерении. */
    public boolean allowsCrossDimension() {
        return this.crossDimension;
    }

    public float red() {
        return ((this.color >> 16) & 0xFF) / 255.0F;
    }

    public float green() {
        return ((this.color >> 8) & 0xFF) / 255.0F;
    }

    public float blue() {
        return (this.color & 0xFF) / 255.0F;
    }

    public static GunTier byId(String id) {
        for (GunTier tier : values()) {
            if (tier.id.equals(id)) {
                return tier;
            }
        }
        return VERDANT;
    }
}
