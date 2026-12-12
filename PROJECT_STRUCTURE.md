# Cấu trúc dự án

```
LiemLevel/
├── pom.xml                       # Maven (khuyến nghị): shade sqlite-jdbc + mysql-connector
├── build-jar.bat                 # Build không cần Maven (chỉ cần JDK 21+)
├── README.md                     # Hướng dẫn đầy đủ
├── PROJECT_STRUCTURE.md          # File này
├── libs/                         # Jar phụ thuộc (compile-only + sqlite driver)
├── build/LiemLevel-1.0.0.jar     # Jar đã build sẵn
└── src/main/
    ├── java/vn/liem/liemlevel/
    │   ├── LiemLevelPlugin.java              # main, wiring, task render/autosave
    │   ├── config/
    │   │   ├── PluginConfig.java             # đọc config.yml
    │   │   └── StatDefinition.java           # 1 stat: id/cost/max/icon/lore
    │   ├── data/
    │   │   ├── Database.java                 # interface async (CompletableFuture)
    │   │   ├── SqlDatabase.java              # JDBC chung + pool connection đơn giản
    │   │   ├── SqliteDatabase.java           # SQLite, pool=1, WAL
    │   │   ├── MySqlDatabase.java            # MySQL, ON DUPLICATE KEY
    │   │   └── PlayerData.java               # level/xp/points/upgrades
    │   ├── level/
    │   │   ├── ExpFormula.java               # quadratic | exponential | linear
    │   │   └── LevelManager.java             # addExp, level-up, render, purchase, reset
    │   ├── hook/
    │   │   └── EcoSkillsHook.java            # add/remove StatModifier + refresh holder
    │   ├── gui/
    │   │   └── UpgradeGui.java               # GUI + Manager (1 listener duy nhất)
    │   ├── command/
    │   │   ├── PlayerCommand.java            # /ll
    │   │   └── AdminCommand.java             # /lladmin
    │   ├── listener/
    │   │   ├── PlayerConnectionListener.java # join load / quit save
    │   │   ├── ExpListener.java              # bắt XP vào
    │   │   ├── LevelGuardListener.java       # chặn level lệch
    │   │   └── XpGuardListener.java          # chặn anvil/enchant/grindstone
    │   ├── placeholder/
    │   │   └── LiemLevelExpansion.java       # %liemlevel_*%
    │   └── util/
    │       ├── Text.java                     # &a + &#RRGGBB
    │       └── ItemBuilder.java              # material / player_head texture
    └── resources/
        ├── plugin.yml
        └── config.yml
```

## Cơ chế cốt lõi

### 1. XP thanh vanilla

```
PlayerExpChangeEvent (amount > 0)
  → event.setAmount(0)                    ← XP gốc không bao giờ tích luỹ
  → LevelManager.addExp(amount)           ← cộng vào hệ thống riêng
      → đủ ngưỡng → level++, +points
      → DB.save()
  → render()                              ← vẽ lại thanh XP từ dữ liệu plugin

Task render (mỗi 2 tick)
  → player.setLevel(data.level())
  → player.setExp(xp / required)
```

Thanh XP **luôn** là ảnh chiếu của dữ liệu plugin, không phải nguồn dữ liệu.
→ Không thể dupe qua anvil / enchant / bottle / mending.

### 2. Bonus modifier (không đè base stat)

```
EcoSkills giữ 2 lớp giá trị:
  base  = LevelMap.get(stat)              ← stat gốc, plugin khác/admin đặt
  bonus = Σ StatModifier(amount)          ← nhiều plugin cùng cộng

getStatLevel() = base + bonus (khi online)

LiemLevel chỉ chạm vào lớp bonus:
  StatModifier(uuid, stat, amount, ADD)
```

UUID **xác định** — cùng player + cùng stat luôn ra cùng UUID:

```java
UUID.nameUUIDFromBytes(("liemlevel:" + playerUuid + ":" + statId).getBytes())
```

Hệ quả:
- `add` nhiều lần → vẫn 1 modifier (không cộng dồn)
- `remove` chính xác tuyệt đối
- Không cần lưu UUID vào DB — tính lại được

### 3. Vòng đời

| Sự kiện | Hành động |
|---|---|
| Join | `DB.load()` → cache → `reapplyAll()` (add modifier) → `render()` |
| Nhận XP | `addExp()` → lên cấp → `+points` → `render()` |
| Mua stat | trừ điểm → `addModifier` → `DB.save()` → `refreshHolders` |
| Quit | `DB.save()` → xoá cache (EcoSkills tự xoá modifier) |
| Reset | `removeAll` → `wipe` → `DB.save()` → `render()` |

### 4. Refresh hiển thị

Sau mỗi thay đổi modifier:

```java
HolderProviderKt.refreshHolders(player);   // tính lại holder
HolderProviderKt.updateEffects(player);    // áp effect (máu, damage...)
```

→ Tăng `health` là thanh máu tăng ngay, không cần relog.

### 5. Hai lớp chống dupe

| Lớp | File | Bắt gì |
|---|---|---|
| 1 | `ExpListener` | XP vào (amount > 0) → chuyển vào hệ thống, zero XP gốc |
| 2 | `LevelGuardListener` | `PlayerLevelChangeEvent` lệch → vẽ lại |
| 3 | `XpGuardListener` | click trong anvil/enchant/grindstone → vẽ lại |

Cộng với task render 2 tick/lần: thanh XP không thể lệch quá 2 tick.

## Ghi chú kỹ thuật

- **Không dùng HikariCP** — tự quản `ConcurrentLinkedQueue<Connection>` nhỏ gọn,
  tránh relocate/shade phức tạp. SQLite pool = 1 (1 writer), MySQL theo config.
- **sqlite-jdbc được nhúng sẵn** trong jar (14 MB) → cài là chạy, không cần
  copy driver vào `plugins/`.
- **API EcoSkills xác minh bằng reflection** trên jar thật (3.67.x):
  `getStatModifier`, `addStatModifier`, `removeStatModifier`,
  `ModifierOperation.ADD`, `Stats.getByID`, `HolderProviderKt.refreshHolders`.
- **29 class nạp sạch** khi test bằng URLClassLoader với jar thật.
