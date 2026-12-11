package com.craft.transformers.groundbridge;

import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class GroundBridgeTeleporterBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction.Axis> SPAN_AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty CENTER = BooleanProperty.create("center");
    public static final BooleanProperty RETURN_PORTAL = BooleanProperty.create("return_portal");
    public static final BooleanProperty SPACE_BRIDGE = BooleanProperty.create("space_bridge");

    private static final VoxelShape X_SPAN_SHAPE = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape Z_SPAN_SHAPE = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

    public GroundBridgeTeleporterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SPAN_AXIS, Direction.Axis.X)
                .setValue(CENTER, false)
                .setValue(RETURN_PORTAL, false)
                .setValue(SPACE_BRIDGE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPAN_AXIS, CENTER, RETURN_PORTAL, SPACE_BRIDGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SPAN_AXIS) == Direction.Axis.X ? X_SPAN_SHAPE : Z_SPAN_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || entity.isPassenger() || entity.isVehicle() || !entity.canChangeDimensions(level, level)) {
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        TFPlayerData tfData = entity.getData(ModAttachments.PLAYER_DATA);
        if (tfData.getGroundBridgeCooldown() > 0) {
            tfData.setGroundBridgeCooldown(12);
            return;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof GroundBridgeTeleporterBlockEntity teleporter)) {
            return;
        }
        GlobalPos panelGlobal = teleporter.getControlPanelPos();
        if (panelGlobal == null) {
            return;
        }

        MinecraftServer server = serverLevel.getServer();
        ServerLevel panelLevel = server.getLevel(panelGlobal.dimension());
        if (panelLevel == null) {
            return;
        }

        BlockEntity panelBe = panelLevel.getBlockEntity(panelGlobal.pos());
        if (!(panelBe instanceof GroundBridgeControlPanelBlockEntity panel) || !panel.isPortalActive()) {
            return;
        }

        BlockPos framePos = panel.getLinkedFramePos();
        if (framePos == null) {
            return;
        }

        boolean isReturn = state.getValue(RETURN_PORTAL);
        ServerLevel targetLevel;
        double destX;
        double destY;
        double destZ;
        int srcFacingIndex;
        int dstFacingIndex;

        if (isReturn) {
            targetLevel = panelLevel;
            srcFacingIndex = panel.getExitDirectionIndex();
            dstFacingIndex = panel.getFrameFacingIndex();
            Direction exitDir = GroundBridgeMultiblock.directionFromIndex(dstFacingIndex);
            destX = framePos.getX() + 0.5 + exitDir.getStepX() * 1.35;
            destY = framePos.getY() + 1.1;
            destZ = framePos.getZ() + 0.5 + exitDir.getStepZ() * 1.35;
        } else {
            targetLevel = server.getLevel(panel.getDestDimension());
            if (targetLevel == null) {
                return;
            }
            srcFacingIndex = panel.getFrameFacingIndex();
            dstFacingIndex = panel.getExitDirectionIndex();
            Direction exitDir = GroundBridgeMultiblock.directionFromIndex(dstFacingIndex);
            BlockPos effectiveDest = panel.getEffectiveDestination();
            destX = effectiveDest.getX() + 0.5 + exitDir.getStepX() * 1.35;
            destY = effectiveDest.getY() + 0.1;
            destZ = effectiveDest.getZ() + 0.5 + exitDir.getStepZ() * 1.35;
        }

        Direction srcPortalFace = GroundBridgeMultiblock.directionFromIndex(srcFacingIndex);
        Direction dstPortalFace = GroundBridgeMultiblock.directionFromIndex(dstFacingIndex);

        // Entering the front of srcPortalFace means moving along srcPortalFace.getOpposite()
        float entryHeadingYaw = srcPortalFace.getOpposite().toYRot();
        float dstExitYaw = dstPortalFace.toYRot();
        float deltaYaw = Mth.wrapDegrees(dstExitYaw - entryHeadingYaw);

        float newYaw = Mth.wrapDegrees(entity.getYRot() + deltaYaw);
        float pitch = entity.getXRot();
        Vec3 oldMotion = entity.getDeltaMovement();
        Vec3 rotatedMotion = oldMotion.yRot((float) -Math.toRadians(deltaYaw));

        tfData.setGroundBridgeCooldown(18);
        serverLevel.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.9F, 1.15F);

        DimensionTransition transition = new DimensionTransition(
                targetLevel,
                new Vec3(destX, destY, destZ),
                rotatedMotion,
                newYaw,
                pitch,
                DimensionTransition.PLAY_PORTAL_SOUND
        );
        Entity moved = entity.changeDimension(transition);
        if (moved != null) {
            moved.setDeltaMovement(rotatedMotion);
            moved.hasImpulse = true;
            moved.getData(ModAttachments.PLAYER_DATA).setGroundBridgeCooldown(18);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GroundBridgeTeleporterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == ModBlockEntities.GROUND_BRIDGE_TELEPORTER.get()
                ? (lvl, p, st, be) -> ((GroundBridgeTeleporterBlockEntity) be).tick(lvl, p, st)
                : null;
    }
}
