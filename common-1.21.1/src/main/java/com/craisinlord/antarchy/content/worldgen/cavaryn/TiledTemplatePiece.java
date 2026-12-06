package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class TiledTemplatePiece extends TemplateStructurePiece {
    public static final ResourceLocation TYPE_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "tiled_template_piece");

    public TiledTemplatePiece(StructureTemplateManager templates, ResourceLocation template, BlockPos pos, Rotation rotation) {
        super(type(), 0, templates, template, template.toString(), settings(rotation), pos);
    }

    public TiledTemplatePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(type(), tag, context.structureTemplateManager(), id -> settings(Rotation.valueOf(tag.getString("Rot"))));
    }

    private static StructurePieceType type() {
        return BuiltInRegistries.STRUCTURE_PIECE.get(TYPE_ID);
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings()
                .setRotation(rotation)
                .setRotationPivot(BlockPos.ZERO)
                .setIgnoreEntities(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", this.placeSettings.getRotation().name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }
}
