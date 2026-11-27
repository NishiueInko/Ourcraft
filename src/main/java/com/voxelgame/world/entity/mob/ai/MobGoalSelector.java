package com.voxelgame.world.entity.mob.ai;

import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.level.World;

import java.util.ArrayList;
import java.util.Objects;

public final class MobGoalSelector {

    private final ArrayList<Entry> entries = new ArrayList<>();

    private boolean updating;

    public void add(MobGoal goal) {
        Objects.requireNonNull(goal);
        if (updating) {
            throw new IllegalStateException("Không thể đăng ký mục tiêu ngay trong nhịp cập nhật");
        }
        int priority = goal.priority();
        int insertion = entries.size();
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (entry.goal == goal) {
                return;
            }
            if (priority < entry.priority && insertion == entries.size()) {
                insertion = i;
            }
        }
        entries.add(insertion, new Entry(goal, priority));
    }

    public void tick(World world, MobEntity mob, float dt) {
        if (!(dt > 0f) || !Float.isFinite(dt)) {
            return;
        }
        if (updating) {
            throw new IllegalStateException("Không thể lồng các nhịp cập nhật mục tiêu");
        }
        updating = true;
        try {
            int count = entries.size();
            for (int i = 0; i < count; i++) {
                Entry entry = entries.get(i);
                entry.retryRemaining = Math.max(0f, entry.retryRemaining - dt);
                if (entry.running && !entry.goal.shouldContinue(world, mob)) {
                    stop(entry, world, mob);
                }
            }
            for (int i = 0; i < count; i++) {
                Entry candidate = entries.get(i);
                if (candidate.running || candidate.retryRemaining > 0f || isBlocked(candidate)) {
                    continue;
                }
                candidate.retryRemaining = candidate.goal.retrySeconds();
                if (candidate.goal.canStart(world, mob)) {
                    for (int j = i + 1; j < count; j++) {
                        Entry running = entries.get(j);
                        if (running.running && (running.controls & candidate.controls) != 0) {
                            stop(running, world, mob);
                        }
                    }
                    candidate.running = true;
                    candidate.goal.start(world, mob);
                }
            }
            for (int i = 0; i < count; i++) {
                Entry entry = entries.get(i);
                if (entry.running) {
                    entry.goal.tick(world, mob, dt);
                }
            }
        } finally {
            updating = false;
        }
    }

    public void stopAll(World world, MobEntity mob) {
        if (updating) {
            throw new IllegalStateException("Không thể dừng bộ chọn ngay trong nhịp cập nhật");
        }
        updating = true;
        try {
            for (int i = 0; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                if (entry.running) {
                    stop(entry, world, mob);
                }
            }
        } finally {
            updating = false;
        }
    }

    private boolean isBlocked(Entry candidate) {
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (entry.priority > candidate.priority) {
                break;
            }
            if (entry.running && (entry.controls & candidate.controls) != 0) {
                return true;
            }
        }
        return false;
    }

    private static void stop(Entry entry, World world, MobEntity mob) {
        entry.running = false;
        entry.goal.stop(world, mob);
    }

    private static final class Entry {
        private final MobGoal goal;
        private final int priority;
        private final int controls;
        private float retryRemaining;
        private boolean running;

        private Entry(MobGoal goal, int priority) {
            this.goal = goal;
            this.priority = priority;
            controls = goal.controls();
        }
    }
}
