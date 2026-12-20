# AGENT.md — Easter's Delight Polymer Patch (Fabric 26.3)

## 1. Vai trò & Mục tiêu
Bạn là **Kỹ sư Minecraft Modding chuyên về Fabric 26.3 và Polymer (Patbox)**.
Nhiệm vụ của dự án là xây dựng một **Polymer Patch Mod** (`eastersdelight-patch`) cho mod **Easter's Delight** (`eastersdelight`, phiên bản `1.3.1` trên Fabric `26.3`), cho phép người chơi dùng **Vanilla Client** (có bật Polymer Resource Pack) tham gia server cài `Easter's Delight` mà **không cần cài mod ở phía client**, trong khi vẫn giữ nguyên 100% cơ chế gameplay, save world, recipe, villager trade và hiển thị đẹp mắt.

Tài liệu luật cứng bắt buộc tuân thủ: xem [RULES.md](file:///home/meohunter/Documents/EasterDelight-patch/RULES.md).

---

## 2. Kiến trúc Dự án & Convention (học từ `Storage-Delight-Patch-26.3`)

### 2.1. Công nghệ & Phiên bản mục tiêu
Tham chiếu từ `ref/Storage-Delight-Patch-26.3` và `ref/EasterDelight-fabric-26.3`:
- **Minecraft**: `26.3`
- **Java**: `25` (`options.release = 25`, `JavaVersion.VERSION_25`)
- **Fabric Loader**: `0.19.5`
- **Fabric API**: `0.161.0+26.3`
- **Polymer**: `0.18.8+26.3` (`eu.pb4:polymer-core`, `polymer-blocks`, `polymer-resource-pack`, `polymer-resource-pack-extras`, `polymer-virtual-entity`, `polymer-autohost`)
- **FactoryTools**: `0.12.2+26.3` (`eu.pb4:factorytools`, `include` trong jar)
- **SGUI**: `2.2.1+26.3` (`eu.pb4:sgui`, `include` trong jar) — dùng để dựng giao diện server-side cho **Egg Painter**.
- **Target Mod (compileOnly)**: `maven.modrinth:easters-delight:llCPGpxJ` (`eastersdelight-fabric-26.3-1.3.1.jar`)
- **Mappings & Loom (đã chốt theo `Storage-Delight-Patch-26.3`)**:
  - `net.fabricmc.fabric-loom-remap` (`1.18-SNAPSHOT` -> `1.18.4`) + `org.relativitymc:modern-yarn:26.3+build.2:v2` + RelativityMC intermediary.
  - Loom tự remap dependency Mojmap (`eastersdelight`, `polymer`, `factorytools`, `sgui`) sang Yarn lúc compile và remap output JAR + Mixin descriptors về Mojmap unobfuscated lúc `remapJar`.
  - Mọi `PacketContext` trên 26.3 đều dùng `net.fabricmc.fabric.api.networking.v1.context.PacketContext`, và `PolymerItem#getPolymerItemModel` nhận 3 tham số `(ItemStack, PacketContext, RegistryView.WrapperLookup)`.

### 2.2. Cấu trúc Package dự kiến
```text
src/main/java/com/meohunter/eastersdelightpatch/   (hoặc group cấu hình ở Phase 1)
├── EastersDelightPatch.java                       # ModInitializer: PolymerResourcePackUtils, ResourcePackExtras, overlays
├── impl/
│   ├── block/
│   │   ├── DyedEggAssets.java                     # Sinh 12 item definition custom_model_data tint + tạo ItemStack/Particle cho DyedEggBlock
│   │   ├── DyedEggElementHolder.java              # ElementHolder (ItemDisplayElement) render 3D DyedEgg theo FACING, BASE_COLOR, PATTERNED, EGG_PATTERN, PATTERN_COLOR
│   │   ├── PolyEggBlock.java                      # FactoryBlock + PolymerTexturedBlock + BSMMParticleBlock (TRIPWIRE rỗng cho trứng, DAYLIGHT_DETECTOR rỗng 6/16 cho Egg Painter)
│   │   └── PolyDyedEggBlock.java                  # FactoryBlock + PolymerTexturedBlock + CustomBreakingParticleBlock cho DyedEggBlock
│   ├── item/
│   │   ├── PolySimpleItem.java                    # PolymerItem cho đồ ăn / block item thường
│   │   ├── PolyEggPatternItem.java                # PolymerItem chọn model theo ModDataComponents.EGG_PATTERN
│   │   └── PolyDyedEggItem.java                   # PolymerItem chọn model theo BASE_COLOR + EGG_PATTERN + PATTERN_COLOR & giữ tooltip
│   ├── gui/
│   │   └── EggPainterGui.java                     # Server-side SGUI (GENERIC_9X3) thay thế EggPainterScreen cho vanilla client
└── mixin/
    ├── register/
    │   ├── ModItemsMixin.java                     # Inject đăng ký PolymerItem.registerOverlay
    │   ├── ModBlocksMixin.java                    # Inject đăng ký PolymerBlock + BlockWithElementHolder overlay
    │   ├── ModDataComponentsMixin.java            # Inject PolymerComponent.registerDataComponent
    │   ├── ModItemGroupsMixin.java                # Redirect Registry.register -> PolymerCreativeModeTabUtils
    │   ├── ModRecipesMixin.java                   # Sync/Polymerize DyeEggRecipe serializer
    │   ├── ModMenuTypesMixin.java                 # PolymerMenuUtils.registerType cho EGG_PAINTER
    │   └── ModVillagersMixin.java                 # PolymerVillagerProfession (CARTOGRAPHER fallback) cho EGG_BUNNY_PROFESSION
    └── block/
        └── EggPainterBlockMixin.java              # Intercept onUse/useWithoutItem (check instanceof ServerWorld) để mở EggPainterGui
```

---

## 3. Kiểm kê đầy đủ thành phần cần Patch từ `ref/EasterDelight-fabric-26.3`

### 3.1. Danh sách Items (9 items — `ModItems.java`)
| ID (`eastersdelight:*`) | Class gốc | Loại | FoodValues | Ghi chú Polymer |
|---|---|---|---|---|
| `egg_painter` | `BlockItem` | BlockItem (`EGG_PAINTER`) | — | Item 2D (`models/item/egg_painter.json`), `isPolymerBlockInteraction = true`. |
| `boiled_egg` | `BlockItem` | Food + Placeable (`BOILED_EGG`) | `4, 0.3f` | Giữ translation key `item.*`, composter 85%, `isPolymerBlockInteraction = true`. |
| `boiled_brown_egg` | `BlockItem` | Food + Placeable (`BOILED_BROWN_EGG`) | `4, 0.3f` | Giữ translation key `item.*`, composter 85%, `isPolymerBlockInteraction = true`. |
| `boiled_blue_egg` | `BlockItem` | Food + Placeable (`BOILED_BLUE_EGG`) | `4, 0.3f` | Giữ translation key `item.*`, composter 85%, `isPolymerBlockInteraction = true`. |
| `egg_slice` | `Item` | Food | `2, 0.3f` | Item thường, composter 85%. Base item nên là đồ ăn vanilla (hoặc item có `CONSUMABLE`/`FOOD` component được Polymer copy tự động). |
| `chocolate_egg` | `Item` | Food | `5, 0.4f` | Item thường, có food component. |
| `bunny_cookie` | `Item` | Food | `FoodValues.COOKIES` (FDR) | Item thường, composter 85%. |
| `egg_pattern` | `EggPatternItem` | Pattern | — | Đọc `eastersdelight:egg_pattern` -> chọn 1 trong 11 model `<pattern>_egg_pattern`; tooltip dòng tên pattern (xám). |
| `dyed_egg` | `DyedEggItem` (`BlockItem`) | Food + Placeable (`DYED_EGG`) | `4, 0.3f` | Đọc `minecraft:base_color`, `eastersdelight:egg_pattern`, `eastersdelight:pattern_color` -> chọn model động + tooltip 2 dòng. |

> **Lưu ý về Base Item cho đồ ăn**: Các item có `DataComponents.FOOD` / `DataComponents.CONSUMABLE` (`boiled_*`, `egg_slice`, `chocolate_egg`, `bunny_cookie`, `dyed_egg`) cần kiểm tra xem `PolymerItem` có tự copy `FOOD`/`CONSUMABLE` sang `Items.TRIAL_KEY` hay cần dùng base item phù hợp để animation ăn & âm thanh ăn hoạt động mượt trên vanilla client.

### 3.2. Danh sách Blocks (5 blocks) & BlockEntities (0)
`Easter's Delight` **không có bất kỳ `BlockEntity` nào**. Toàn bộ dữ liệu block nằm trong `BlockState`.

| ID (`eastersdelight:*`) | Class gốc | BlockState Properties | VoxelShape | Cơ chế đặc biệt |
|---|---|---|---|---|
| `egg_painter` | `EggPainterBlock` | `FACING` (4 hướng) | Ghép 3 box (cao tối đa 6/16) | Mở `EggPainterMenu`, cần nền đỡ (`canSurvive`), là POI của `egg_bunny`, `isPathfindable = false`. |
| `boiled_egg` | `BoiledEggBlock` extends `AbstractEggBlock` | `FACING` (4 hướng) | `box(6,0,6, 10,6,10)` | Dẫm/rơi vỡ thành 1–2 `egg_slice`, dùng dao (`#c:tools/knife`) cắt theo FDR `CuttingBoardRecipe`, cần nền đỡ. |
| `boiled_brown_egg` | `BoiledEggBlock` | `FACING` (4 hướng) | `box(6,0,6, 10,6,10)` | Giống `boiled_egg`. |
| `boiled_blue_egg` | `BoiledEggBlock` | `FACING` (4 hướng) | `box(6,0,6, 10,6,10)` | Giống `boiled_egg`. |
| `dyed_egg` | `DyedEggBlock` extends `AbstractEggBlock` | `FACING` (4) × `BASE_COLOR` (16) × `PATTERNED` (2) × `EGG_PATTERN` (11) × `PATTERN_COLOR` (16) = **22,528 states** | `box(6,0,6, 10,6,10)` | Giống `AbstractEggBlock` + drop/clone giữ nguyên color & pattern + **client tintindex 0 & 1** (`BlockColorHandler`). |

> **Lưu ý về Client BlockState & Collision**:
> - Tất cả 5 block đều nhỏ hơn 1 block (`noOcclusion()`, cao 6/16).
> - Dùng `Barrier` làm client blockstate có thể gây cảm giác hộp va chạm full-block (16×16×16) khiến người chơi không bước thấp lên được như trứng thật; hoặc dùng block không cản trở / hộp nhỏ như `TURTLE_EGG` (trùng khớp kích thước trứng & hitbox `box(3,0,3, 12,7,12)`!) hoặc `TRIPWIRE` / `STRUCTURE_VOID` / `BARRIER` tùy loại (cần test cảm giác `stepOn` / `fallOn` / right-click / đào block trên vanilla client). Đối với `egg_painter`, có thể dùng `REPEATER`/`CARPET`/slab nhỏ hoặc `BARRIER` + `BlockStateModel` / `ItemDisplayElement`.

### 3.3. Hệ thống Màu & Pattern của Dyed Eggs
- **Custom Data Components (`ModDataComponents.java`)**:
  1. `eastersdelight:pattern_color` (`DataComponentType<DyeColor>`)
  2. `eastersdelight:egg_pattern` (`DataComponentType<EggPattern>`)
  *(Màu nền dùng vanilla `minecraft:base_color` — `DataComponents.BASE_COLOR`)*.
- **Enum `EggPattern` (11 mẫu)**:
  `stripes` (0), `stripes_2` (1), `stripes_3` (2), `dipped` (3), `split` (4), `waves` (5), `dots` (6), `petals` (7), `creeper` (8), `heart` (9), `blocks` (10).
- **16 `DyeColor`**: toàn bộ 16 màu vanilla (`white` .. `black`).
- **Custom Crafting Recipe (`ModRecipes.java` / `DyeEggRecipe.java`)**:
  - `eastersdelight:dye_paintable_egg` (`CustomRecipe`): 1 `#eastersdelight:paintable_eggs` + 1 `DyeItem` -> `dyed_egg` có `BASE_COLOR`.
  - Cần đăng ký `RecipeSerializer` với Polymer để không lỗi sync recipe book cho vanilla client.
- **Hiển thị 2D (Item)**:
  - Mod gốc sinh sẵn **2,675 file** trong `models/item/`:
    - 16 model không họa tiết: `eastersdelight:item/<base>_dyed_egg`
    - 16 × 15 × 11 = 2,640 model có họa tiết (2 layer): `eastersdelight:item/<base>_dyed_egg_<pattern>_<patternColor>`
    - 11 model pattern: `eastersdelight:item/<pattern>_egg_pattern`
    - 8 model item đơn giản còn lại (`boiled_egg`, `boiled_brown_egg`, `boiled_blue_egg`, `egg_slice`, `chocolate_egg`, `bunny_cookie`, `egg_painter`, `dyed_egg`).
  - Các texture màu được vanilla client tự sinh runtime nhờ `assets/minecraft/atlases/blocks.json` (`minecraft:paletted_permutations` với `eastersdelight:dyed_egg/color_key` + 16 palette).
  - **Chiến lược Polymer cho Item**: Do `items/dyed_egg.json` và `items/egg_pattern.json` gốc dùng predicate `minecraft:component` trên `eastersdelight:*` (bị strip với vanilla client), ta sẽ bridge thư mục `models/item` sang `items/` (hoặc tạo item definition) và trong `PolyDyedEggItem#getPolymerItemModel` / `PolyEggPatternItem#getPolymerItemModel` trả về trực tiếp `Identifier` của model tương ứng!
- **Hiển thị 3D (Placed `DyedEggBlock`)**:
  - `models/block/dyed_egg.json` dùng `tintindex: 0` (`egg`).
  - `models/block/dyed_egg_patterned.json` + 11 model `dyed_egg_<pattern>.json` dùng `tintindex: 0` (`egg`) và `tintindex: 1` (`pattern`).
  - **Chiến lược Polymer cho Block 3D**: Tạo **12 item model definition** (1 cho `dyed_egg` không họa tiết + 11 cho `dyed_egg_<pattern>`) trong resource pack của patch, khai báo `"tints": [{"type": "minecraft:custom_model_data", "index": 0}, {"type": "minecraft:custom_model_data", "index": 1}]`. Khi render `DyedEggBlock` bằng `ItemDisplayElement`, set `DataComponents.CUSTOM_MODEL_DATA` với 2 màu RGB (`BASE_COLOR.getTextureDiffuseColor()`, `PATTERN_COLOR.getTextureDiffuseColor()`) và xoay theo `FACING`. Chỉ cần 12 file JSON để render chuẩn xác toàn bộ **22,528** trạng thái!

### 3.4. GUI / ScreenHandler của Egg Painter (`ModMenuTypes`, `EggPainterMenu`, `EggPainterScreen`)
- **MenuType**: `eastersdelight:egg_painter` (`EggPainterMenu extends ItemCombinerMenu`).
- **Bố cục gốc (5 slot chức năng)**:
  - Slot `0` (`EGG_SLOT`, x=49, y=20): nhận `#eastersdelight:paintable_eggs`
  - Slot `1` (`BASE_COLOR_SLOT`, x=31, y=49): nhận `DyeItem`
  - Slot `2` (`PATTERN_SLOT`, x=49, y=49): nhận `ModItems.EGG_PATTERN`
  - Slot `3` (`PATTERN_COLOR_SLOT`, x=67, y=49): nhận `DyeItem` (phải **khác màu** `BASE_COLOR_SLOT` thì họa tiết mới áp dụng)
  - Slot `4` (`RESULT_SLOT`, x=125, y=49): xuất `dyed_egg` đã tô màu/họa tiết
- **Hành vi khi lấy kết quả (`onTake`)**:
  - Trừ 1 item ở `EGG_SLOT` và `BASE_COLOR_SLOT`.
  - Nếu có đủ `PATTERN_SLOT` + `PATTERN_COLOR_SLOT` (khác màu nền) -> trừ thêm 1 ở cả 2 slot này.
  - Phát `level.levelEvent(1044, blockPos, 0)` (tiếng bàn rèn/cartography).
- **UI gốc (`EggPainterScreen`)**:
  - Texture nền: `textures/gui/container/egg_painter.png`.
  - 3 sprite ô trống: `empty_slot_egg`, `empty_slot_color`, `empty_slot_pattern`.
  - 4 tooltip khi hover vào ô trống (`eastersdelight.container.egg_painter.missing_*_tooltip`).
- **Chiến lược Polymer cho GUI**:
  - Đăng ký `ModMenuTypes.EGG_PAINTER` để không gửi custom screen packet tới vanilla client.
  - Dùng **SGUI (`SimpleGui` với `ScreenHandlerType.GENERIC_9X3`)** khi người chơi tương tác `EggPainterBlock`:
    - Bố trí 4 ô input + 1 ô output trực quan (kèm nút/icon hướng dẫn ở các ô trang trí hoặc custom font texture `egg_painter.png`).
    - Tự động trả lại item trong 4 ô input vào túi đồ / rơi ra đất khi đóng GUI (giống `ItemCombinerMenu#removed`).
    - Bảo đảm giữ nguyên 100% logic ghép màu/pattern, check khoảng cách block còn tồn tại, âm thanh `levelEvent(1044)`, và `onCraftedBy`.

### 3.5. VillagerProfession (`egg_bunny`), POI & Trades (`ModVillagers.java`)
- **POI**: `eastersdelight:egg_bunny_poi` gắn với `ModBlocks.EGG_PAINTER` (ticketCount=1, searchDistance=1).
  - **QUAN TRỌNG trên Fabric 26.3 (`fabric-registry-sync-v0`)**: `BuiltInRegistries.POINT_OF_INTEREST_TYPE` **có gắn `RegistryAttribute.SYNCED`** (đồng bộ qua `ByteBufCodecs.registryValue` cho debug subscription & tag `#minecraft:acquirable_job_site`). Nếu không đăng ký với Polymer, Fabric Registry Sync sẽ **kick Vanilla Client ngay khi join**!
- **VillagerProfession**: `eastersdelight:egg_bunny`
  - Display name: `entity.minecraft.villager.eastersdelight.egg_bunny`
  - Work sound: `SoundEvents.VILLAGER_WORK_CARTOGRAPHER`
  - 5 `TradeSet` data-driven (`eastersdelight:egg_bunny/level_1` .. `level_5`) trỏ tới các `VillagerTrade` JSON trong `src/main/generated/data/eastersdelight/`.
- **Textures**:
  - `textures/entity/villager/profession/egg_bunny.png` (+ `.mcmeta`)
  - `textures/entity/zombie_villager/profession/egg_bunny.png` (+ `.mcmeta`)
- **Chiến lược Polymer**:
  - Đăng ký `PolymerSyncedObject.setSyncedObject(BuiltInRegistries.POINT_OF_INTEREST_TYPE, ModVillagers.EGG_BUNNY_POI, ...)` map về `PoiTypes.CARTOGRAPHER` (`PointOfInterestTypes.CARTOGRAPHER` trong Yarn) để vừa đánh dấu server entry (không bị Fabric Registry Sync kick và không rò rỉ tag `#minecraft:acquirable_job_site`), vừa có fallback vanilla an toàn.
  - Đăng ký `PolymerSyncedObject.setSyncedObject(BuiltInRegistries.VILLAGER_PROFESSION, ModVillagers.EGG_BUNNY_PROFESSION, ...)` trả về profession vanilla (`VillagerProfession.CARTOGRAPHER`) khi sync tới vanilla client để không gây crash/disconnect khi gặp dân làng Egg Bunny.
  - Mọi giao dịch (mua bán `dyed_egg`, `egg_pattern`, `chocolate_egg`, v.v.) vẫn dùng `MerchantMenu` vanilla của Minecraft và tự động qua `PolymerItem` để hiển thị đúng item/tooltip.

### 3.6. Creative Tab (`ModItemGroups.java`)
- `eastersdelight:item_group` (`MOD_TAB`): chứa tất cả item, 11 `egg_pattern`, và (nếu config bật) toàn bộ biến thể `dyed_egg`.
- **Chiến lược Polymer**: Redirect `Registry.register` trong `ModItemGroups.<clinit>` sang `PolymerCreativeModeTabUtils.registerPolymerCreativeModeTab(...)` giống `StorageDelightCreativeTabRegistryMixin`.

### 3.7. Assets / Models / Textures cần đồng bộ qua Polymer Resource Pack
1. **Gọi `PolymerResourcePackUtils.addModAssets("eastersdelight")`** để tự động gom toàn bộ:
   - `assets/eastersdelight/lang/*.json` (`en_us`, `nl_nl`, `ru_ru`, `uk_ua`, `zh_cn`)
   - `assets/eastersdelight/textures/block/*.png` (16 textures)
   - `assets/eastersdelight/textures/item/*.png` (19 textures)
   - `assets/eastersdelight/textures/dyed_egg/patterns/*.png` (12 textures)
   - `assets/eastersdelight/textures/palettes/dyed_egg/*.png` (17 palette textures: `color_key` + 16 màu)
   - `assets/eastersdelight/textures/gui/**` (GUI background + 3 empty slot sprites)
   - `assets/eastersdelight/models/block/*.json` (6 hand-authored + 11 generated)
   - `assets/eastersdelight/models/item/*.json` (2,675 generated item models)
   - `assets/eastersdelight/blockstates/*.json` (5 blockstates)
   - `assets/eastersdelight/items/*.json` (9 item definitions — lưu ý override/bổ sung cho `dyed_egg` và `egg_pattern`)
   - **`assets/minecraft/atlases/blocks.json`** (CỰC KỲ QUAN TRỌNG: chứa `paletted_permutations` cho toàn bộ 16 màu × 11 pattern + base dyed egg).
2. **Gọi `PolymerResourcePackUtils.addModAssets("eastersdelight-patch")`** (cho tài nguyên bổ sung của patch mod, ví dụ font/GUI texture nếu dùng).
3. **Bridge Models (`ResourcePackExtras` / `RESOURCE_PACK_CREATION_EVENT`)**:
   - Bridge `eastersdelight:block` (cho `egg_painter`, `boiled_egg`, `boiled_brown_egg`, `boiled_blue_egg`).
   - Bridge `eastersdelight:item` (để `PolyDyedEggItem` và `PolyEggPatternItem` trỏ trực tiếp tới từng model item cụ thể không phụ thuộc modded component).
   - Sinh tự động 12 item definition có `custom_model_data` tint cho `block/dyed_egg` và `block/dyed_egg_<pattern>` phục vụ `DyedEggElementHolder`.

---

## 4. Checklist 5 Phase Phát triển

### Phase 1: Khởi tạo Project Gradle, Mixin & Hạ tầng Polymer
- [x] Thiết lập `build.gradle`, `gradle.properties`, `settings.gradle`, `gradlew` cho Fabric 26.3 + Java 25 + Polymer `0.18.8+26.3` + FactoryTools `0.12.2+26.3` + SGUI `2.2.1+26.3` + compile dependency `eastersdelight`.
- [x] Tạo `fabric.mod.json`, `eastersdelight-patch.mixins.json`, và `EastersDelightPatch` (`ModInitializer`).
- [x] Cấu hình `PolymerResourcePackUtils.addModAssets("eastersdelight")` và `ResourcePackExtras`.
- [x] Đăng ký `ModDataComponentsMixin` (`PolymerComponent.registerDataComponent` cho `PATTERN_COLOR`, `EGG_PATTERN`), `ModItemGroupsMixin`, `ModRecipesMixin`.
- [x] Verify: `./gradlew build` thành công 100%.

### Phase 2: Polymer hóa toàn bộ Items & Hệ thống Dyed Egg / Egg Pattern (2D)
- [x] Viết `PolySimpleItem`, `PolyEggPatternItem`, `PolyDyedEggItem` (thread-safe, không mutate stack gốc).
- [x] Bridge `models/item` sang `items/` để vanilla client hiển thị đủ 11 `egg_pattern` và toàn bộ biến thể `dyed_egg` (kèm `paletted_permutations`).
- [x] Đảm bảo Food/Consumable items (`boiled_*`, `egg_slice`, `chocolate_egg`, `bunny_cookie`, `dyed_egg`) ăn được bình thường trên vanilla client; giữ nguyên tooltip của `DyedEggItem` và `EggPatternItem`.
- [x] Gắn `ModItemsMixin` đăng ký `PolymerItem.registerOverlay` cho cả 9 item.
- [x] Verify: `./gradlew build` thành công.

### Phase 3: Polymer hóa toàn bộ Blocks & 3D Dyed Egg Tinting
- [x] Viết `PolyEggBlock` + `BlockStateModelManager` cho `egg_painter` (empty `DAYLIGHT_DETECTOR`, cao đúng 6/16), `boiled_egg`, `boiled_brown_egg`, `boiled_blue_egg` (empty `TRIPWIRE`, `overridePlayerCollisions = true` để khớp collision phía client và tránh rubber-banding).
- [x] Sinh 12 item definition có `custom_model_data` tint (index 0 & 1) trong `RESOURCE_PACK_CREATION_EVENT` (`assets/eastersdelight-patch/items/dyed_egg_3d/*.json`) cho `dyed_egg` block.
- [x] Viết `PolyDyedEggBlock` + `DyedEggElementHolder` (`ItemDisplayElement`, `ItemDisplayContext.NONE`, `yaw=180`, xoay `leftRotation` khớp `FACING`, `overridePlayerCollisions = true`) render 3D `DyedEggBlock` chuẩn màu nền, họa tiết, màu họa tiết và hạt vỡ `CustomBreakingParticleBlock`; xác nhận `getDroppedStacks`/`getPickStack` giữ nguyên data component.
- [x] Gắn `ModBlocksMixin` đăng ký `PolymerBlock.registerOverlay` + `BlockWithElementHolder.registerOverlay`.
- [x] Verify: `./gradlew build --warning-mode all` thành công, đã đối chiếu descriptor Mixin sau remap với JAR gốc `easters-delight-llCPGpxJ.jar`.

### Phase 4: Server-Side GUI cho Egg Painter & Villager `egg_bunny`
- [x] Đăng ký `ModMenuTypesMixin` (`PolymerMenuUtils.registerType` cho `EGG_PAINTER` để an toàn với Polymer).
- [x] Xây dựng `EggPainterGui` bằng SGUI (`SimpleGui` 9×3) tái hiện đầy đủ 4 ô input, 1 ô output, icon/tooltip hướng dẫn, trừ nguyên liệu (trừ pattern + pattern dye khi khác màu nền), cảnh báo khi trùng màu, Shift-click craft & quick-move, âm thanh `WorldEvents.SMITHING_TABLE_USED` (`1044`), kiểm tra `stillValid`, trả item khi đóng GUI.
- [x] Viết `EggPainterBlockMixin` intercept `onUse`/`useWithoutItem` (check `instanceof ServerWorld` & `instanceof ServerPlayerEntity`) để mở `EggPainterGui` và chặn `createScreenHandlerFactory`/`getMenuProvider` trả về `null` (ngăn rò rỉ raw `eastersdelight:egg_painter` `MenuType`).
- [x] Viết `ModVillagersMixin` đăng ký `PolymerSyncedObject` cho cả `EGG_BUNNY_POI` (map về `PointOfInterestTypes.CARTOGRAPHER` vì `POINT_OF_INTEREST_TYPE` có `RegistryAttribute.SYNCED` trên Fabric 26.3) và `EGG_BUNNY_PROFESSION` (map về `VillagerProfession.CARTOGRAPHER`), giữ nguyên 5 level trade phía server.
- [x] Sửa `ModRecipesMixin` trả về vanilla fallback tường minh `RepairItemRecipe.SERIALIZER` thay vì `null`.
- [x] Verify: `./gradlew clean build` thành công, đã đối chiếu descriptor Mixin sau remap với JAR gốc `easters-delight-llCPGpxJ.jar`.

### Phase 5: Kiểm thử toàn diện & Tối ưu Resource Pack
- [ ] Rà soát toàn bộ luật cứng trong `RULES.md` (thread-safety, `instanceof ServerWorld`/`ServerLevel`, không Mixin Polymer lên vanilla, không registry replacement).
- [ ] Kiểm tra log sinh Polymer Resource Pack (đảm bảo không missing texture/model, `atlases/blocks.json` được merge sạch).
- [ ] Test kịch bản thực tế: đặt/cắt/dẫm trứng, tô trứng bằng Crafting Table & Egg Painter GUI, giao dịch với Egg Bunny Villager, Creative Tab.
- [ ] Chạy `./gradlew build` cuối cùng và đóng gói bản release.
