package com.fst.tothesky.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "com.mrh0.buildersaddition.arcade.games.ArcadeSnake", remap = false)
public interface ArcadeSnakeAccessor {
    @Accessor("score")
    int tothesky$getScore();

    @Accessor("isDead")
    boolean tothesky$isDead();
}
