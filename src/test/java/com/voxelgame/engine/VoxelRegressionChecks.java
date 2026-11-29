package com.voxelgame.engine;

/**
 * Bộ chạy toàn bộ kiểm thử hồi quy CPU (không cần OpenGL) cho task Gradle
 * {@code regressionChecks}.
 *
 * <p>Mỗi lớp kiểm thử trong package {@code com.voxelgame.engine} tự triển khai
 * {@code run()} và ném {@link AssertionError} khi một điều kiện không đạt. Bộ chạy
 * này gọi lần lượt tất cả các lớp theo thứ tự cố định để kết quả lặp lại được, và
 * dừng ngay ở lỗi đầu tiên để log dễ đọc.</p>
 */
public final class VoxelRegressionChecks {

    /** Ngăn khởi tạo: lớp chỉ chứa hàm main. */
    private VoxelRegressionChecks() {
    }

    /** Chạy toàn bộ 19 bộ kiểm thử CPU rồi in tổng kết. */
    public static void main(String[] args) {
        CamelHuskBehaviorChecks.run();
        CamelMountChecks.run();
        CloseHostileChecks.run();
        CombatAndLivingChecks.run();
        CombatItemsChecks.run();
        EquineMountChecks.run();
        GameModeChecks.run();
        MobAssetAndModelChecks.run();
        MobGoalChecks.run();
        MobLootChecks.run();
        MobPhysicsChecks.run();
        MobSpawnTableChecks.run();
        NeutralSnowChecks.run();
        OopArchitectureChecks.main(args);
        PlainsAnimalChecks.run();
        ProjectileChecks.run();
        RabbitFoxChecks.run();
        RangedHostileChecks.run();
        ResourcePackChecks.run();
        SurvivalWorldChecks.run();
        System.out.println("VoxelRegressionChecks: toàn bộ 20 bộ kiểm thử CPU đã đạt.");
    }
}
