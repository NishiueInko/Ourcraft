package com.voxelgame.engine;

public final class RegressionTest {

    private RegressionTest() {
    }

    public static void main(String[] args) {
        CamelHuskBehaviorTest.run();
        CamelMountTest.run();
        CloseHostileTest.run();
        CombatAndLivingTest.run();
        CombatItemsTest.run();
        EquineMountTest.run();
        GameModeTest.run();
        MobAssetAndModelTest.run();
        MobGoalTest.run();
        MobLootTest.run();
        MobPhysicsTest.run();
        MobSpawnTableTest.run();
        NeutralSnowTest.run();
        ArchitectureTest.main(args);
        PlainsAnimalTest.run();
        ProjectileTest.run();
        RabbitFoxTest.run();
        RangedHostileTest.run();
        ResourcePackTest.run();
        SurvivalWorldTest.run();
        System.out.println("RegressionTest: toàn bộ 20 bộ kiểm thử CPU đã đạt.");
    }
}
