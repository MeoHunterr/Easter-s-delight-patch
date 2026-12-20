# RULES.md — Hard Rules for Polymer Patching (Fabric 26.3)

Tài liệu này quy định các **luật cứng (bắt buộc tuân thủ)** khi phát triển Polymer Patch cho `Easter's Delight` trên Minecraft 26.3 / Fabric. Mọi PR, commit hoặc thay đổi code vi phạm các luật này đều bị coi là không hợp lệ.

---

## ANTI-HALLUCINATION & VERIFICATION RULES
1. KHÔNG ĐOÁN API/TARGET: Mọi tên class, method, field, Mixin target, DataComponent, hay Registry ID phải được đọc trực tiếp từ `ref/EasterDelight-fabric-26.3`, `ref/Storage-Delight-Patch-26.3` hoặc docs từ Context7. Không tìm thấy thì phải dừng lại báo rõ, cấm tự bịa.
2. BẰNG CHỨNG BẮT BUỘC: Mọi kết luận "Đã xong / Đã khớp / PASS" phải kèm bằng chứng thực tế (đường dẫn file + số dòng, hoặc stdout/stderr thật của lệnh terminal vừa chạy). Nếu chưa chạy lệnh, bắt buộc ghi `UNVERIFIED`.
3. KHÔNG SỬA TEST CHO QUA: Khi test fail hoặc build lỗi, phải sửa code nguồn hoặc phân tích rõ nguyên nhân — cấm xóa assertion hay tắt check để làm xanh build.

## 1. Bảo vệ mã nguồn tham khảo
- **TUYỆT ĐỐI KHÔNG chỉnh sửa, xóa, di chuyển hoặc tạo file mới trong thư mục `ref/`.** `ref/` chỉ dùng để đọc tham khảo (`ref/EasterDelight-fabric-26.3` và `ref/Storage-Delight-Patch-26.3`).

## 2. An toàn luồng (Thread-Safety)
- Các callback của Polymer (`getPolymerBlockState`, `getPolymerItem`, `getPolymerItemModel`, `modifyBasePolymerItemStack`, `getPolymerReplacement`, v.v.) có thể được gọi từ **Netty I/O threads** (off-thread), không chỉ từ Server Main Thread.
- **KHÔNG** mutate các cấu trúc dữ liệu chia sẻ không an toàn luồng bên trong callback Polymer.
- **KHÔNG** mutate `ItemStack` gốc (`stack`) truyền vào `modifyBasePolymerItemStack(out, stack, context)` — chỉ được chỉnh sửa `out`.
- Ưu tiên dùng `record`, `Map.of` / `EnumMap` bất biến (khởi tạo 1 lần lúc startup), hoặc `ConcurrentHashMap` nếu cần cache động.

## 3. Kiểm tra phía Server (`instanceof ServerWorld` / `ServerLevel`)
- Trước mọi thao tác server-side (tạo/cập nhật `ElementHolder`, gửi packet, mở GUI server-side, spawn particle/sound, xử lý tương tác block/entity), **LUÔN** kiểm tra:
  - Yarn: `if (world instanceof ServerWorld serverWorld)`
  - Mojmap: `if (level instanceof ServerLevel serverLevel)`
- Tuyệt đối không giả định `World`/`Level` luôn là phía server và không gọi các class `net.minecraft.client.*` ở common/server code.

## 4. Cấm tuyệt đối các Anti-Pattern của Polymer
- **KHÔNG implement Polymer interface lên vanilla Block/Item/Entity qua Mixin.**
  - Ví dụ cấm: `@Mixin(CraftingTableBlock.class) ... implements PolymerBlock`.
  - Chỉ gắn Polymer lên đối tượng của mod đích thông qua overlay API:
    - `PolymerItem.registerOverlay(item, polymerItem)`
    - `PolymerBlock.registerOverlay(block, polymerBlock)`
    - `BlockWithElementHolder.registerOverlay(block, polymerBlock)`
    - `PolymerSyncedObject.setSyncedObject(registry, entry, syncedObject)`
- **KHÔNG thêm `BlockState` property vào bất kỳ non-polymer block nào** (vanilla block hoặc block chưa được polymer hóa hoàn toàn). Không thay đổi `StateDefinition` của `Easter's Delight` trừ khi bất khả kháng (ưu tiên giữ nguyên 100% BlockState của mod gốc để tương thích save world).
- **KHÔNG dùng registry replacement** (không ghi đè / thay thế entry đã đăng ký trong `BuiltInRegistries` / `Registries`). Luôn giữ nguyên object gốc của `Easter's Delight` và đăng ký overlay / sync wrapper lên nó.

## 5. Đồng bộ Registry & Component cho Vanilla Client
- Mọi đối tượng đăng ký vào registry mà có thể xuất hiện trong packet gửi tới vanilla client **BẮT BUỘC** phải được Polymer xử lý để tránh client bị kick/disconnect:
  - **Items**: `PolymerItem.registerOverlay(...)`
  - **Blocks**: `PolymerBlock.registerOverlay(...)` + `BlockWithElementHolder.registerOverlay(...)`
  - **DataComponentTypes**: Đăng ký với `PolymerComponent.registerDataComponent(...)` cho `eastersdelight:pattern_color` và `eastersdelight:egg_pattern`.
  - **CreativeModeTab**: Chuyển hướng đăng ký sang `PolymerCreativeModeTabUtils.registerPolymerCreativeModeTab(...)`.
  - **RecipeSerializers**: Đảm bảo `eastersdelight:dye_paintable_egg` được sync an toàn (`PolymerSyncedObject` / `PolymerObject` hoặc không rò rỉ serializer lạ tới vanilla client).
  - **MenuTypes**: Đảm bảo `eastersdelight:egg_painter` được đánh dấu/chặn gửi raw custom screen packet tới vanilla client; thay bằng server-side GUI (SGUI).
  - **VillagerProfession**: Đảm bảo `eastersdelight:egg_bunny` có `PolymerSyncedObject` thay thế bằng một profession vanilla (ví dụ `VillagerProfession.CARTOGRAPHER` hoặc `FARMER`) khi gửi `VillagerData` tới vanilla client.
- **KHÔNG** dựa vào logic client-only của mod gốc cho vanilla client:
  - `BlockColorRegistry` (`BlockColorHandler`) không chạy trên vanilla client -> phải chuyển màu qua `ItemDisplayElement` với `custom_model_data` tints hoặc model đã bake màu.
  - `items/dyed_egg.json` và `items/egg_pattern.json` gốc dùng predicate `minecraft:component` trên component của mod (`eastersdelight:*`) sẽ **không hoạt động** trên vanilla client -> server phải chọn trực tiếp model tương ứng trong `getPolymerItemModel(...)`.

## 6. Polymer Resource Pack
- **LUÔN** gọi `PolymerResourcePackUtils.addModAssets("eastersdelight")` (và `addModAssets` cho chính patch mod nếu patch mod chứa thêm assets/items/font) trong `ModInitializer#onInitialize()`.
- Sử dụng `ResourcePackExtras.forDefault().addBridgedModelsFolder(...)` hoặc `RESOURCE_PACK_CREATION_EVENT` khi cần bridge `models/block` / `models/item` sang `items/` hoặc tạo item definition có `tints`.
- Đảm bảo `assets/minecraft/atlases/blocks.json` (`paletted_permutations` của `eastersdelight`) được đóng gói đúng trong Polymer Resource Pack.

## 7. Quy trình Verify bắt buộc
- **LUÔN** chạy `./gradlew build` để verify compile, mixin refmap/remapping và đóng gói JAR **sau mỗi thay đổi code**.
- Không chuyển sang phase tiếp theo khi `./gradlew build` còn lỗi hoặc warning Mixin nghiêm trọng.
