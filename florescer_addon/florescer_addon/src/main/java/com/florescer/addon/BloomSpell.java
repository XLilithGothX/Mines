package com.florescer.addon;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Florescer: age como farelo de osso no bloco mirado (e numa area ao redor).
 * Em grama vazia faz nascer vegetacao ao redor; em arvores (mudas), flores e plantacoes faz crescer/florescer.
 */
public class BloomSpell extends AbstractSpell {
    private static final int RANGE = 24;

    private final ResourceLocation spellId = new ResourceLocation(FlorescerAddon.MODID, "florescer");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(8)
            .setCooldownSeconds(8)
            .build();

    public BloomSpell() {
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 15;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, net.minecraft.world.entity.LivingEntity caster) {
        return List.of(Component.translatable("spell.florescer_addon.florescer.radius", getRadius(spellLevel)));
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BONE_MEAL_USE);
    }

    private int getRadius(int spellLevel) {
        // nivel 1 = 1 bloco ao redor ... nivel 8 = 4 blocos
        return 1 + spellLevel / 2;
    }

    private BlockHitResult findTargetBlock(Level level, LivingEntity caster) {
        Vec3 start = caster.getEyePosition();
        Vec3 end = start.add(caster.getLookAngle().scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return findTargetBlock(level, entity) != null;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            BlockHitResult hit = findTargetBlock(level, entity);
            if (hit != null) {
                bloom(level, hit.getBlockPos(), getRadius(spellLevel));
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private void bloom(Level level, BlockPos center, int radius) {
        // "bone meal" virtual: nao consome item nenhum
        ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 64);

        // 1) bloco mirado primeiro (grama vazia -> espalha vegetacao ao redor, como o farelo de osso)
        boolean grewTarget = BoneMealItem.growCrop(boneMeal, level, center);
        if (!grewTarget) {
            // mirou no chao sob uma planta/muda: tenta o bloco de cima
            grewTarget = BoneMealItem.growCrop(boneMeal, level, center.above());
        }
        if (grewTarget) {
            BoneMealItem.addGrowthParticles(level, center, 15);
        }

        // 2) area ao redor: mudas, flores, plantacoes, etc.
        int r2 = radius * radius;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (pos.equals(center) || pos.distSqr(center) > r2) continue;
            BlockPos p = pos.immutable();
            if (BoneMealItem.growCrop(boneMeal, level, p)) {
                BoneMealItem.addGrowthParticles(level, p, 8);
            }
        }
    }
}
