package com.wajumod.registry;

import com.wajumod.WajuMod;
import com.wajumod.block.CameraTripodBlock;
import com.wajumod.block.FloorMatBlock;
import com.wajumod.block.HorizontalDecorBlock;
import com.wajumod.block.LightstickBlock;
import com.wajumod.block.MrtPoleBlock;
import com.wajumod.block.PeacockAuraLightBlock;
import com.wajumod.block.PeacockLightBlock;
import com.wajumod.block.PlushieCarrierBlock;
import com.wajumod.block.SpeakerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WajuMod.MOD_ID);

    public static final List<RegistryObject<Block>> ALL_SCENERY_BLOCKS = new ArrayList<>();

    private static final VoxelShape MRT_SEAT_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 2.0, 16.0, 7.0, 15.5),
            Block.box(0.0, 7.0, 12.0, 16.0, 16.0, 15.5)
    );

    private static final VoxelShape CINEMA_SEAT_SHAPE = Shapes.or(
            Block.box(1.5, 0.0, 2.5, 14.5, 7.0, 15.0),
            Block.box(1.5, 7.0, 11.5, 14.5, 16.0, 15.5),
            Block.box(0.0, 4.0, 2.0, 2.0, 10.5, 14.5),
            Block.box(14.0, 4.0, 2.0, 16.0, 10.5, 14.5)
    );

    private static final VoxelShape CINEMA_STEP_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0),
            Block.box(0.0, 8.0, 8.0, 16.0, 16.0, 16.0)
    );

    private static final VoxelShape TIERED_SHELF_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 6.0),
            Block.box(0.0, 0.0, 6.0, 16.0, 9.0, 11.0),
            Block.box(0.0, 0.0, 11.0, 16.0, 14.0, 16.0)
    );

    // === A. 地墊 (Floor Mats) ===
    public static final RegistryObject<Block> PICNIC_MAT = registerScenery("picnic_mat",
            () -> new FloorMatBlock(matProps(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> BLUE_TARP_MAT = registerScenery("blue_tarp_mat",
            () -> new FloorMatBlock(matProps(MapColor.COLOR_BLUE)));
    public static final RegistryObject<Block> CHECKERED_MAT = registerScenery("checkered_mat",
            () -> new FloorMatBlock(matProps(MapColor.COLOR_PINK)));
    public static final RegistryObject<Block> STARRY_MAT = registerScenery("starry_mat",
            () -> new FloorMatBlock(matProps(MapColor.COLOR_PURPLE)));

    // === B. 台灣常見消防設備造景 (Taiwan Fire Safety Equipment) ===
    public static final RegistryObject<Block> FIRE_HYDRANT_BOX = registerScenery("fire_hydrant_box",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_RED).lightLevel(s -> 4),
                    Block.box(1.0, 0.0, 10.0, 15.0, 16.0, 16.0)));
    public static final RegistryObject<Block> FIRE_EXTINGUISHER = registerScenery("fire_extinguisher",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_RED),
                    Block.box(4.5, 0.0, 4.5, 11.5, 14.0, 11.5)));
    public static final RegistryObject<Block> EXIT_SIGN = registerScenery("exit_sign",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_GREEN).lightLevel(s -> 11),
                    Block.box(1.0, 5.0, 12.0, 15.0, 14.0, 16.0)));
    public static final RegistryObject<Block> FIRE_ALARM_PANEL = registerScenery("fire_alarm_panel",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_RED).lightLevel(s -> 5),
                    Block.box(4.0, 3.0, 12.5, 12.0, 14.0, 16.0)));
    public static final RegistryObject<Block> ESCAPE_DESCENDER = registerScenery("escape_descender",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_RED),
                    Block.box(2.0, 1.0, 11.0, 14.0, 15.0, 16.0)));
    public static final RegistryObject<Block> FIRE_HYDRANT_OUTDOOR = registerScenery("fire_hydrant_outdoor",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_RED),
                    Block.box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0)));

    // === C. 台灣捷運造景 (Taiwan MRT Scenery) ===
    public static final RegistryObject<Block> MRT_SEAT = registerScenery("mrt_seat",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_LIGHT_BLUE),
                    MRT_SEAT_SHAPE));
    public static final RegistryObject<Block> MRT_PRIORITY_SEAT = registerScenery("mrt_priority_seat",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_BLUE),
                    MRT_SEAT_SHAPE));
    public static final RegistryObject<Block> MRT_HANDRAIL_POLE = registerScenery("mrt_handrail_pole",
            () -> new MrtPoleBlock(metalDecorProps(MapColor.METAL)));
    public static final RegistryObject<Block> MRT_HANGING_STRAP = registerScenery("mrt_hanging_strap",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.QUARTZ),
                    Block.box(0.0, 5.0, 6.0, 16.0, 16.0, 10.0)));
    public static final RegistryObject<Block> MRT_FLOOR = registerScenery("mrt_floor",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(1.5f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> MRT_WALL_PANEL = registerScenery("mrt_wall_panel",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(1.5f).sound(SoundType.METAL)));
    public static final RegistryObject<Block> MRT_WINDOW = registerScenery("mrt_window",
            () -> new HorizontalDecorBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.6f)
                            .sound(SoundType.GLASS).noOcclusion(),
                    Block.box(0.0, 0.0, 6.5, 16.0, 16.0, 9.5)));
    public static final RegistryObject<Block> MRT_DOOR_GLASS = registerScenery("mrt_door_glass",
            () -> new HorizontalDecorBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f)
                            .sound(SoundType.METAL).noOcclusion(),
                    Block.box(0.0, 0.0, 6.5, 16.0, 16.0, 9.5)));
    public static final RegistryObject<Block> MRT_ROUTE_MAP = registerScenery("mrt_route_map",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.QUARTZ).lightLevel(s -> 8),
                    Block.box(0.0, 4.0, 13.5, 16.0, 14.0, 16.0)));
    public static final RegistryObject<Block> MRT_LED_DISPLAY = registerScenery("mrt_led_display",
            () -> new HorizontalDecorBlock(
                    metalDecorProps(MapColor.COLOR_BLACK).lightLevel(s -> 9),
                    Block.box(0.0, 8.0, 12.0, 16.0, 15.0, 16.0)));

    // === D. 台灣電影院造景 (Taiwan Movie Theater Seats & Scenery) ===
    public static final RegistryObject<Block> CINEMA_SEAT_RED = registerScenery("cinema_seat_red",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_RED, SoundType.WOOL),
                    CINEMA_SEAT_SHAPE));
    public static final RegistryObject<Block> CINEMA_SEAT_BLUE = registerScenery("cinema_seat_blue",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_BLUE, SoundType.WOOL),
                    CINEMA_SEAT_SHAPE));
    public static final RegistryObject<Block> CINEMA_SEAT_VIP = registerScenery("cinema_seat_vip",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_BROWN, SoundType.WOOL),
                    CINEMA_SEAT_SHAPE));
    public static final RegistryObject<Block> CINEMA_CARPET = registerScenery("cinema_carpet",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> CINEMA_STEP_LIGHT = registerScenery("cinema_step_light",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_BLACK, SoundType.STONE).lightLevel(s -> 6),
                    CINEMA_STEP_SHAPE));

    // === E. 音響 (Bluetooth Speaker with 18 Songs!) ===
    public static final RegistryObject<Block> SPEAKER = registerScenery("speaker",
            () -> new SpeakerBlock(metalDecorProps(MapColor.COLOR_BLACK)
                    .lightLevel(state -> state.getValue(SpeakerBlock.POWERED) ? 6 : 0)));

    // === F. 應援與創意娃聚小物件 (Lightsticks, Peacock Strobe, Carrier Bag & Props) ===
    public static final RegistryObject<Block> PEACOCK_LIGHT = registerScenery("peacock_light",
            () -> new PeacockLightBlock(propProps(MapColor.SNOW, SoundType.AMETHYST)
                    .lightLevel(state -> !state.getValue(PeacockLightBlock.LIT) ? 0
                            : (state.getValue(PeacockLightBlock.PULSE) ? 15 : 3))));

    // Internal invisible wide-area dynamic strobe light relay (auto-expires back to air, no item/tab)
    public static final RegistryObject<Block> PEACOCK_AURA_LIGHT = BLOCKS.register("peacock_aura_light",
            () -> new PeacockAuraLightBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .replaceable()
                    .noCollission()
                    .noOcclusion()
                    .air()
                    .noLootTable()
                    .lightLevel(state -> state.getValue(PeacockAuraLightBlock.LEVEL))));
    public static final RegistryObject<Block> LIGHTSTICK_STAND = registerScenery("lightstick_stand",
            () -> new LightstickBlock(propProps(MapColor.COLOR_LIGHT_BLUE, SoundType.AMETHYST)
                    .lightLevel(s -> 10)));
    public static final RegistryObject<Block> PLUSHIE_CARRIER_BAG = registerScenery("plushie_carrier_bag",
            () -> new PlushieCarrierBlock(propProps(MapColor.SNOW, SoundType.GLASS)));
    public static final RegistryObject<Block> PLUSHIE_SHELF = registerScenery("plushie_shelf",
            () -> new HorizontalDecorBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.6f)
                            .sound(SoundType.GLASS).noOcclusion(),
                    TIERED_SHELF_SHAPE));
    public static final RegistryObject<Block> CAMERA_TRIPOD = registerScenery("camera_tripod",
            () -> new CameraTripodBlock(metalDecorProps(MapColor.COLOR_BLACK)));
    public static final RegistryObject<Block> FOLDING_STOOL = registerScenery("folding_stool",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_LIGHT_BLUE, SoundType.WOOD),
                    Block.box(2.0, 0.0, 3.0, 14.0, 8.0, 13.0)));
    public static final RegistryObject<Block> MEETUP_SIGNBOARD = registerScenery("meetup_signboard",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.WOOD, SoundType.WOOD),
                    Block.box(2.0, 0.0, 3.0, 14.0, 14.0, 13.0)));
    public static final RegistryObject<Block> ACRYLIC_STAND = registerScenery("acrylic_stand",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_CYAN, SoundType.GLASS),
                    Block.box(3.0, 0.0, 5.0, 13.0, 12.0, 11.0)));
    public static final RegistryObject<Block> SNACK_BOX = registerScenery("snack_box",
            () -> new HorizontalDecorBlock(
                    propProps(MapColor.COLOR_ORANGE, SoundType.WOOD),
                    Block.box(3.0, 0.0, 4.0, 13.0, 8.0, 12.0)));

    private static BlockBehaviour.Properties matProps(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(0.25f)
                .sound(SoundType.WOOL)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties metalDecorProps(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(1.2f)
                .sound(SoundType.METAL)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties propProps(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(0.4f)
                .sound(sound)
                .noOcclusion();
    }

    private static RegistryObject<Block> registerScenery(String name, Supplier<Block> supplier) {
        RegistryObject<Block> obj = BLOCKS.register(name, supplier);
        ALL_SCENERY_BLOCKS.add(obj);
        return obj;
    }

    private ModBlocks() {}
}
