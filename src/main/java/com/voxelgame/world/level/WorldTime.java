package com.voxelgame.world.level;

public final class WorldTime {

    private static final int TICKS_PER_DAY = 24_000;
    private static final int TICKS_PER_QUARTER = TICKS_PER_DAY / 4;
    private static final double FULL_TURN = Math.PI * 2.0;

    private double tick = 1_000;
    private long dayCount;
    private boolean fastForward;
    private boolean visitedMilestone;
    private float sunX;
    private float sunY;

    public WorldTime() {
        updateOrbit();
    }

    public void update(double seconds) {
        tick += seconds * (fastForward ? 400 : 20);
        long elapsedDays = (long) (tick / TICKS_PER_DAY);
        dayCount += elapsedDays;
        tick -= elapsedDays * TICKS_PER_DAY;
        updateOrbit();
    }

    public void nextMilestone() {
        tick = visitedMilestone ? ((int) tick / TICKS_PER_QUARTER + 1) * TICKS_PER_QUARTER : 0;
        visitedMilestone = true;
        update(0);
    }

    public void toggleFastForward() {
        fastForward = !fastForward;
    }

    private void updateOrbit() {
        double angle = tick / TICKS_PER_DAY * FULL_TURN;
        double curved = angle - 0.08 * Math.sin(2 * angle);
        sunX = (float) Math.cos(curved);
        sunY = (float) Math.sin(curved);
    }

    public float sunX() {
        return sunX;
    }

    public float sunY() {
        return sunY;
    }

    public long dayCount() {
        return dayCount;
    }

    public int tickOfDay() {
        return (int) tick;
    }

    public int minuteOfDay() {
        return ((int) (tick * 1_440 / TICKS_PER_DAY) + 360) % 1_440;
    }
}
