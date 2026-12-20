# PROMPT: Xây dựng Plugin "Naruto" (Folia 1.21.11)

> Đây là prompt để đưa cho AI code (Claude, Gemini, v.v.) — copy toàn bộ file này
> và dán vào. File được soạn dựa trên việc đọc trực tiếp 2 plugin bạn đã có
> (`Phuc Ma Ngu Tru TInh` / PMNTT và `Vo Luong Khong Xu` / SixEyesPlugin) để đảm bảo
> plugin Naruto mới khớp convention, style code, và cách dùng Folia scheduler
> giống hệt 2 plugin kia.

Bạn là lập trình viên Java chuyên Minecraft Paper/Folia plugin. Nhiệm vụ: viết
plugin **Naruto** — plugin thứ 3 trong bộ 3 plugin "sức mạnh anime" cho server,
song song với 2 plugin đã có:

| Plugin | Package | Lệnh | Chủ đề |
|---|---|---|---|
| PMNTT | `me.sukuna.pmntt` | `/pmntt` | Sukuna (JJK) — Phục Ma Ngự Trù Tử |
| SixEyesPlugin | `com.sixeyes` | `/jjk` | Gojo (JJK) — Vô Lượng Không Xứ |
| **Naruto (mới)** | `com.naruto` | `/naruto` | Naruto — Chakra/Tộc/Dojutsu/Jutsu |

---

## 0. Convention BẮT BUỘC phải giữ giống 2 plugin cũ

Đọc kỹ — đây là style đã dùng xuyên suốt 2 plugin hiện có, plugin mới phải nhất quán:

1. **Whitelist 2 người chơi** — y hệt pattern trong `SixEyesPlugin.java`:
   ```java
   public static final Set<String> NARUTO_PLAYERS =
           Set.of("dieuanhcuti", "hanmeomeoz"); // so sánh lowercase

   public static boolean isNaruto(Player player) {
       return NARUTO_PLAYERS.contains(player.getName().toLowerCase());
   }
   ```
   Dùng bản lowercase-Set này (kiểu SixEyes), KHÔNG dùng bản so khớp hoa/thường
   như PMNTT (`Set.of("DieuAnhCuti","HanMeoMeoz")` so trực tiếp `player.getName()`)
   — bản đó dễ lỗi nếu người chơi gõ tên khác hoa/thường. Check whitelist ở:
   `onCommand`, `onTabComplete`, mọi vòng lặp broadcast/scheduler định kỳ.

   **Admin Override — chặn TUYỆT ĐỐI với người ngoài whitelist** (chặn cả
   state, không chỉ chặn lệnh):
   - Không mở được menu (`isNaruto()` check ngay đầu handler mở menu).
   - Không chọn được clan/dojutsu.
   - Không dùng được bất kỳ skill/jutsu/biến hình nào.
   - **Không có entry trong `Map<UUID, Long> chakra`** — người ngoài whitelist
     KHÔNG được cấp chakra, không hiện BossBar. (Điều này cũng xác nhận cách
     hiểu ở mục 5.5.2: nội tại Baryon chỉ trừ được chakra nếu mục tiêu nằm
     trong whitelist — người ngoài whitelist vốn không có entry chakra nào
     để trừ.)

2. **Folia-safe tuyệt đối** — KHÔNG dùng `Bukkit.getScheduler()` (BukkitScheduler
   cũ, không an toàn trên Folia). Chỉ dùng:
   - `Bukkit.getGlobalRegionScheduler().runAtFixedRate(...)` — vòng lặp toàn cục
     (regen chakra, cập nhật boss bar, quét "đang nhìn ai").
   - `Bukkit.getRegionScheduler().run(...)` / `.runDelayed(...)` — tác vụ 1 lần
     tại 1 location cụ thể (particle, damage AOE).
   - `player.getScheduler().run(plugin, task, null)` — tác vụ gắn theo player
     (áp buff, mở menu, xử lý click).
   - Mọi `ScheduledTask` phải lưu vào `Map<UUID, ScheduledTask>` và bị `cancel()`
     trong `onDisable()` + khi player quit — giống `cancelAllTasks()` (PMNTT) và
     `cleanupPlayer()` (SixEyes).

3. **Text & âm thanh** — dùng `LegacyComponentSerializer.legacyAmpersand()` cho
   chat message thường (`&6[Naruto] ...`), dùng Adventure `Component` +
   `Title.title(...)` cho hiệu ứng lớn hiện chữ + tiếng Nhật (y hệt cách
   `PMNTTCommand` hiện "領土拡大（Khai triển lãnh địa）"). Particle dùng enum
   `Particle` vanilla, sound dùng enum `Sound` vanilla — không cần lib ngoài.
   **Lưu ý:** cả 2 plugin hiện tại đều KHÔNG dùng ProtocolLib/PacketEvents, nên
   mọi hiệu ứng "chỉ mình caster thấy" là không khả thi nếu không thêm lib packet
   — xem ghi chú ở mục 4 (Sharingan/Byakugan).

4. **Thiết kế OP/Admin Power — KHÔNG cân bằng PvP.** Đây là plugin "quyền năng
   admin" riêng cho 2 tài khoản ở mục 1, không phải hệ PvP công bằng cho cả
   server — áp dụng cho **toàn bộ** hệ thống (tộc, dojutsu, jutsu, biến hình).
   Khi code, luôn theo thứ tự ưu tiên:
   1. **Hiệu ứng hoành tráng** (particle dày, sound to, title/subtitle,
      knockback mạnh) **quan trọng hơn** cân bằng gameplay.
   2. **Sức mạnh vượt xa người chơi thường** — mọi số liệu damage/tầm/chi phí
      chakra trong file này là **sàn đề xuất, không phải trần**. 2 plugin cũ
      đã đặt tiền lệ "số to" (Cleave 120 damage/nhát, Form2 phạm vi 5000
      block) — cứ đẩy cao hơn nữa nếu muốn, không cần né one-shot-kill hay
      giữ số liệu "hợp lý" theo chuẩn PvP thông thường.

5. **Version Folia** — `pom.xml` của PMNTT đang dùng
   `dev.folia:folia-api:1.21.11-R0.1-SNAPSHOT` (đúng bản bạn yêu cầu). Còn
   `SixEyesPlugin` hiện dùng `io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT`
   (lệch bản, không phải folia-api). **Plugin Naruto nên theo bản của PMNTT**
   (folia-api 1.21.11). Không bắt buộc nhưng nên sửa luôn SixEyesPlugin cho
   khớp — bạn có thể yêu cầu riêng nếu muốn.

6. **"Ultimate Treatment" — áp dụng cho Kirin, Chibaku Tensei, Meteor, Shinra
   Tensei, Amaterasu, Susanoo, Kurama, Baryon.** Mọi kỹ năng này bắt buộc đủ
   5 yếu tố sau khi kích hoạt (các mục 4/5/6 bên dưới sẽ tham chiếu ngược lại
   điểm này thay vì lặp lại mô tả):
   1. `Title` dòng lớn = tên kỹ năng bằng **tiếng Nhật**.
   2. Subtitle (dòng nhỏ, cùng `Title`) = tên/mô tả bằng **tiếng Việt**.
   3. Âm thanh lớn — `volume` cao (2.0f-4.0f), ưu tiên sound "nặng":
      `Sound.ENTITY_WITHER_SPAWN`, `ENTITY_ENDER_DRAGON_GROWL`,
      `ENTITY_LIGHTNING_BOLT_THUNDER`.
   4. Particle dày đặc — nhiều vòng đồng tâm hoặc phun liên tục 1-2 giây,
      không phải 1 cụm nhỏ như jutsu thường.
   5. "Rung màn hình" — áp velocity nhẹ, ngẫu nhiên hướng, cho **mọi player
      trong bán kính** (kể cả người ngoài whitelist nếu đứng gần — đây là
      hiệu ứng môi trường như nổ, không phải buff cá nhân):
      ```java
      for (Player nearby : loc.getWorld().getPlayers()) {
          if (nearby.getLocation().distance(loc) <= shakeRadius) {
              nearby.getScheduler().run(plugin, t -> {
                  double dx = (Math.random() - 0.5) * shakeStrength;
                  double dz = (Math.random() - 0.5) * shakeStrength;
                  nearby.setVelocity(nearby.getVelocity().add(new Vector(dx, 0.05, dz)));
              }, null);
          }
      }
      ```
      `shakeStrength` đề xuất 0.15-0.3; gọi lặp lại 2-3 lần cách nhau vài
      tick lúc kích hoạt để cảm giác rung liên tục thay vì 1 cú giật.

7. **Server Broadcast — CHỈ 5 skill: Kirin, Meteor, Chibaku Tensei, Baryon
   Mode, Susanoo** (không phải toàn bộ 8 skill có Ultimate Treatment ở mục
   0.6 — Shinra Tensei/Amaterasu/Kurama KHÔNG broadcast). Mỗi lần kích hoạt 1
   trong 5 skill này (1 lần lúc bắt đầu, KHÔNG lặp lại trong lúc duy trì với
   Susanoo/Baryon):
   - `Bukkit.broadcast(...)` toàn server, format:
     `"&6[SHINOBI] &f<player> &7đã sử dụng &e<skill>"`.
   - Phát `Sound.ENTITY_LIGHTNING_BOLT_THUNDER` cho **mọi player đang
     online** (loop `Bukkit.getOnlinePlayers()`, gọi `.playSound(...)` từng
     người — khác với "rung màn hình" ở mục 0.6 vốn giới hạn theo bán kính,
     cái này không giới hạn khoảng cách).

---

## 1. Setup dự án

```xml
<groupId>com.naruto</groupId>
<artifactId>naruto-plugin</artifactId>
<version>1.0-SNAPSHOT</version>
<properties>
    <maven.compiler.source>21</maven.compiler.source>
    <maven.compiler.target>21</maven.compiler.target>
</properties>
<repositories>
    <repository>
        <id>papermc</id>
        <url>https://repo.papermc.io/repository/maven-public/</url>
    </repository>
</repositories>
<dependencies>
    <dependency>
        <groupId>dev.folia</groupId>
        <artifactId>folia-api</artifactId>
        <version>1.21.11-R0.1-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
<!-- + maven-compiler-plugin (release 21) + maven-shade-plugin, y hệt pom.xml của PMNTT -->
```

`plugin.yml`:
```yaml
name: Naruto
version: 1.0
main: com.naruto.NarutoPlugin
api-version: "1.21"
folia-supported: true
description: "Naruto — Chakra, Tộc, Dojutsu, Jutsu"
authors: [naruto]

commands:
  naruto:
    description: "Naruto — lệnh chính"
    usage: "/naruto [menu|clan|dojutsu|<tên jutsu>|stop|status]"
    permission: naruto.use
    aliases: [shinobi]

permissions:
  naruto.use:
    description: "Cho phép dùng lệnh /naruto"
    default: op
```
(Permission node + whitelist code song song — "phòng thủ 2 lớp" giống PMNTT.)

Cấu trúc package đề xuất (song song PMNTT):
```
com.naruto/
├── NarutoPlugin.java          (main class)
├── commands/NarutoCommand.java
├── listeners/NarutoListener.java   (damage/dodge, look-detection, join/quit)
├── menu/NarutoMenu.java            (hub + 3 sub-menu)
├── chakra/ChakraManager.java       (hệ Chakra — xem mục 2)
├── clan/ClanManager.java           (hệ Tộc — xem mục 3)
├── dojutsu/DojutsuManager.java     (hệ Dojutsu — xem mục 4)
├── jutsu/JutsuManager.java         (10 jutsu — xem mục 5)
└── transform/TransformManager.java (Kurama/Baryon — xem mục 5.5)
```

---

## 2. Hệ thống Chakra

**Kiểu dữ liệu:** `long`, KHÔNG dùng `int` (int tràn số ở ~2.1 tỷ, không đủ chứa 10B).

- Max Chakra mặc định: **10,000,000,000 (10B)** — đúng như bạn yêu cầu.
- Regen thụ động: đề xuất **100,000,000/giây (1%/giây)** → hồi đầy trong ~100s
  nếu không dùng gì. Chạy qua `GlobalRegionScheduler.runAtFixedRate` mỗi 20 tick.
- Lưu trữ: `Map<UUID, Long> chakra` trong bộ nhớ (RAM) — giống toàn bộ state
  của 2 plugin cũ (không có DB/persistence nào cả). Chakra reset về max khi
  server restart / khi player join lần đầu trong phiên. Nếu muốn Chakra được
  lưu qua các lần restart thì cần nói rõ — mặc định KHÔNG lưu.
- Hiển thị: **BossBar** (Adventure — `net.kyori.adventure.bossbar.BossBar`, vì
  2 plugin cũ đã dùng Adventure Component/Title, nên dùng BossBar Adventure
  cho nhất quán, không dùng `org.bukkit.boss.BossBar` kiểu cũ).
  `player.showBossBar(bar)`, cập nhật `bar.progress((float)(chakra/(double)max))`
  mỗi vài tick trong cùng vòng lặp regen. Progress PHẢI ép kiểu `double` trước
  khi chia — chia `long/long` sẽ làm tròn về 0.
- Trừ chakra khi cast: nếu không đủ → hủy, gửi message
  `"&9[Chakra] Không đủ chakra! Cần X, hiện có Y"` (không trừ, không thực thi kỹ năng).

**Bảng chi phí đề xuất** (đơn vị: % max = 10B, có thể chỉnh hằng số):

| Kỹ năng | Chi phí | Ghi chú |
|---|---|---|
| Bật Dojutsu (Sharingan/Byakugan/Rinnegan) | 0.5%/giây khi bật | trừ liên tục khi đang toggle ON |
| Goukakyuu, Housenka, Suiryuudan, Phong Nhận, Tường Đất | 5% (500M) | jutsu cơ bản |
| Chidori | 8% (800M) | |
| Shinra Tensei | 10% (1B) | |
| Amaterasu | 15% (1.5B) một lần | không có duy trì thêm |
| Susanoo | 20% (2B) một lần | buff theo thời gian, xem mục 4 |
| Kirin | 25% (2.5B) | ultimate |
| Meteor / Chibaku Tensei | 30% (3B) mỗi cái | ultimate |

Không cần cooldown riêng cho từng skill (giống triết lý hiện tại — cả 2 plugin
cũ đều để cooldown = 0 và chỉ dựa vào chakra/thao tác thủ công để giới hạn) —
chỉ cần 1 cooldown chống-spam ngắn (~1 giây) để tránh cast liên tục trong 1 tick.

---

## 3. Hệ thống Tộc (Clan)

Người chơi chọn 1 tộc qua menu hoặc `/naruto clan <tên>` — **chọn lại tự do
bất cứ lúc nào** (không khóa vĩnh viễn, giống tinh thần toggle Infinity/Immortal
của SixEyes). Lưu `Map<UUID, Clan> currentClan` trong bộ nhớ.

| Tộc | Buff | Cách hiện thực |
|---|---|---|
| Uchiha | +30% sát thương kỹ năng (jutsu) | nhân hệ số vào damage trong `JutsuManager`, không phải Attribute API |
| Uzumaki | +30% Chakra tối đa | nhân vào `maxChakra` khi tính cho player này |
| Hyuga | +25% tốc độ đánh | `Attribute.GENERIC_ATTACK_SPEED` modifier |
| Senju *(đề xuất)* | +20% máu tối đa | `Attribute.GENERIC_MAX_HEALTH` modifier |
| Nara *(đề xuất)* | +20% tốc độ hồi Chakra | nhân vào tốc độ regen/giây |
| Akimichi *(đề xuất)* | +knockback resistance, +15% sát thương cận chiến | `Attribute.GENERIC_KNOCKBACK_RESISTANCE` + damage flag |
| Yamanaka *(đề xuất)* | +50% phạm vi phát hiện của Byakugan/tầm nhìn dò tìm | tăng bán kính quét trong `DojutsuManager` |

(4 tộc đánh dấu *đề xuất* — bạn chỉ nêu buff cho Uchiha/Uzumaki/Hyuga, mình đề
xuất thêm cho đủ 7 tộc theo tinh thần từng tộc trong nguyên tác. Đổi thoải mái.)

---

## 4. Dojutsu

**Model:** mỗi người chỉ có **1 dojutsu đang active** tại một thời điểm — enum
`Dojutsu { NONE, SHARINGAN, MANGEKYOU, BYAKUGAN, RINNEGAN }`, chọn qua menu hoặc
`/naruto dojutsu <tên>`. Mangekyou = nâng cấp của Sharingan (giữ toàn bộ hiệu
ứng bị động của Sharingan + mở khóa Amaterasu/Susanoo) — giống hệt pattern
"Purple yêu cầu Blue+Red" đã có trong SixEyes' `AbilityMenu`.

### Sharingan
- **Nhìn xuyên tường 1m:** raycast bằng `World#rayTraceBlocks` từ mắt caster
  đến player mục tiêu trong tầm ngắm; nếu số block đặc chắn giữa 2 người ≤ 1 →
  apply `PotionEffectType.GLOWING` lên mục tiêu (để caster thấy outline xuyên
  tường). **Giới hạn kỹ thuật:** không có ProtocolLib nên Glowing sẽ hiện với
  TẤT CẢ người trên server thấy được, không chỉ riêng caster. Với server chỉ
  2 người dùng plugin thì không ảnh hưởng nhiều, nhưng nên biết trước.
- **Nhìn vào người chơi khác → âm thanh + đứng im:** chạy raycast "đang nhìn
  ai" mỗi tick trong vòng lặp `GlobalRegionScheduler` (chỉ cho player có
  Sharingan/Mangekyou active). Khi phát hiện đang nhìn thẳng 1 player khác:
  phát `Sound.ENTITY_ENDERMAN_STARE` cho cả 2 bên (âm thanh "bị nhìn chằm
  chằm" có sẵn trong vanilla, hợp chủ đề Sharingan); áp
  `PotionEffect(SLOWNESS, 20, 255, true, false)` lên mục tiêu, refresh liên
  tục mỗi tick trong lúc còn bị nhìn (mất hiệu lực ngay khi caster nhìn chỗ
  khác) — pattern giống hệt cách `InfinityListener` khóa chân kẻ tấn công
  bằng Slowness 255. **Nhìn liên tục đủ 3 giây thì leo thang thành genjutsu
  đầy đủ — xem mục 5.5.3.**
- **Né đòn 20%:** listener `EntityDamageByEntityEvent` (ưu tiên HIGH, giống
  `InfinityListener`) — nếu nạn nhân có Sharingan/Mangekyou active, roll
  20% → `event.setCancelled(true)` + particle/sound né đòn.

### Mangekyou (yêu cầu dojutsu = MANGEKYOU)
- **Amaterasu** (`/naruto amaterasu`): hiện `Title` 2 dòng — dòng lớn
  "天照" (Amaterasu), dòng nhỏ "(Amaterasu — Lửa Đen)" — y hệt cách
  `PMNTTCommand` hiện tiêu đề tiếng Nhật+Việt. Khóa lửa vào entity đang nhìn:
  lưu `Map<UUID, ScheduledTask> amaterasuTasks`, dùng
  `victim.getScheduler().runAtFixedRate(...)` gọi `victim.setFireTicks(200)`
  mỗi 10 tick — reset liên tục khiến nước/mưa không dập được (đây là cách
  hiện thực "lửa không thể tắt" khả thi trong vanilla). Particle
  `Particle.SOUL_FIRE_FLAME` + `Particle.SMOKE` bao quanh nạn nhân cho cảm
  giác "lửa đen". Chỉ dừng khi caster gọi `/naruto stop` (huỷ task, giống
  hệt cách `/pmntt stop` huỷ `sureHitTasks`/`domainTasks`).
- **Susanoo** (`/naruto susanoo`): hiện `Title` "須佐能乎 (Susanoo)" tương tự.
  Bản buff đầy đủ (thay thế đề xuất Resistance II/Strength II ban đầu của
  mình) đã được xác nhận và mở rộng ở **mục 5.5.4**.

### Byakugan (yêu cầu dojutsu = BYAKUGAN)
- **X-ray mob/player gần:** vòng lặp `GlobalRegionScheduler` mỗi ~10 tick,
  quét toàn bộ mob/player trong bán kính 40 block (Yamanaka +50% → 60 block),
  apply `GLOWING` cho tất cả — cùng giới hạn "ai cũng thấy glow" như Sharingan.
- **Nhìn chakra đối thủ:** khi đang nhìn thẳng 1 player (dùng lại hàm
  raycast ở phần Sharingan), gửi action bar
  `"&3[Byakugan] TenDichThu: X / 10,000,000,000 Chakra"`.

### Rinnegan (yêu cầu dojutsu = RINNEGAN)
- **Shinra Tensei** (`/naruto shinra`): sóng đẩy lùi hình cầu — copy trực tiếp
  pattern "Red" trong `AbilityManager.castRed()` (đẩy + damage mọi entity
  trong bán kính), đổi particle sang `Particle.EXPLOSION`/`END_ROD` cho hợp
  chủ đề trọng lực.
- **Meteor** *(đoán: bạn viết "chịu hồi thiên thạch" — mình hiểu là "triệu hồi
  thiên thạch", tức 1 kỹ năng riêng ngoài Chibaku Tensei; sai thì sửa lại câu
  này)*: `/naruto meteor` — spawn `Fireball`/`WitherSkull` từ trên cao rơi
  xuống vị trí caster đang nhìn, nổ diện rộng khi chạm đất. **Server
  Broadcast (mục 0.7)** khi kích hoạt.
- **Chibaku Tensei** (`/naruto chibaku`): hút toàn bộ entity trong bán kính
  vào 1 điểm trung tâm (copy pattern "Blue" — `spawnBlueSphereShell` +
  attraction task của SixEyes), kèm `LEVITATION` cho các entity bị hút, particle
  tạo hình khối cầu đá (`Particle.BLOCK_CRACK` với `Material.STONE`) bao quanh
  tâm. Bản đơn giản này KHÔNG di chuyển block thật (an toàn, không lag/không
  cần dọn dẹp) — nếu muốn bản "hút cả block thật" thì cần dùng WorldEdit/FAWE
  (đã có sẵn trong dependency của PMNTT) nhưng phức tạp và rủi ro lag hơn.
  **Server Broadcast (mục 0.7)** khi kích hoạt.

---

## 5. Jutsu theo hệ (10 kỹ năng, không cần dojutsu, chỉ cần đủ Chakra)

Áp dụng buff Uchiha (+30% dmg) nếu caster thuộc tộc Uchiha.

| Hệ | Jutsu | Cách hiện thực (dựa theo pattern có sẵn) |
|---|---|---|
| Katon (火) | **Goukakyuu** (豪火球の術) | 1 quả cầu lửa lớn bắn thẳng hướng nhìn — spawn `Fireball` entity hoặc AOE nổ tại điểm va chạm đầu tiên |
| Katon | **Housenka** (鳳仙火の術) | Nhiều quả cầu lửa nhỏ (5-8) bắn tỏa hình quạt — copy pattern spread-angle của `Cleave.java` nhưng bắn projectile thay vì particle tĩnh |
| Raiton (雷) | **Chidori** (千鳥) | Lao thẳng về trước (velocity boost) + damage cao khi chạm địch cận chiến, particle `ELECTRIC_SPARK` theo vệt chạy, sound `ENTITY_WARDEN_SONIC_BOOM` (gần giống "tiếng chim hàng ngàn con") |
| Raiton | **Kirin** (麒麟) | Sét đánh diện rộng từ trên trời tại vị trí đang nhìn — `world.strikeLightning(loc)` + damage AOE lớn, đây là ultimate nên hiệu ứng nên hoành tráng nhất (particle+sound to nhất bảng) + **Server Broadcast (mục 0.7)** |
| Suiton (水) | **Thủy Long Đạn** (水龍弾の術) | Projectile hình rắn/rồng di chuyển theo đường cong tới mục tiêu — particle `Particle.SPLASH`/`DRIPPING_WATER` nối thành chuỗi, damage+knockback khi chạm |
| Fuuton (風) | **Phong Nhận** | Lưỡi gió cắt theo đường thẳng hẹp (line, không phải cone rộng như Cleave) — hitbox hẹp tầm xa, particle `SWEEP_ATTACK`+`CLOUD` |
| Doton (土) | **Tường Đất** (土流壁の術) | Đặt tạm 1 bức tường block (đất/đá) trước mặt caster theo hướng nhìn — copy pattern bảo vệ khối tạm thời của `TempleProtection.java` (đăng ký vùng bảo vệ, không cho phá), tự thu hồi sau ~20 giây hoặc khi gọi `/naruto stop` |

---

## 5.5. Biến Hình Tối Thượng (Ultimate Transformations)

2 trạng thái buff toàn thân, **độc lập với Tộc/Dojutsu** (không cần tộc hay
dojutsu nào để dùng), **loại trừ lẫn nhau** (bật cái này tự tắt cái kia nếu
đang bật) — quản lý bằng `TransformManager` riêng (xem mục 1), enum
`Transform { NONE, KURAMA, BARYON }` lưu `Map<UUID, Transform>`.

> **Nhắc lại mục 0.6:** amplifier PotionEffect đánh số từ 0 → "Strength V" =
> amplifier **4**, "Strength X" = amplifier **9**, "Jump Boost III" =
> amplifier **2**, "Jump Boost V" = amplifier **4**, "Wither III" = amplifier
> **2**, "Blindness II" = amplifier **1**.

### 5.5.1. Kurama Chakra Mode (九喇嘛モード)
`/naruto kurama` — toggle: gọi lại lần nữa hoặc `/naruto stop` để tắt sớm.

- **Yêu cầu:** tối thiểu 5B chakra để kích hoạt, trừ thẳng 5B khi bật *(hiểu
  "yêu cầu tối thiểu" = chi phí kích hoạt, không phải ngưỡng phải duy trì
  suốt 120s — sai ý thì báo mình đổi sang mô hình "tụt dưới 5B thì tự tắt")*.
- **Thời gian:** 120 giây, tự tắt khi hết giờ (`player.getScheduler()
  .runDelayed(...)` ở tick 2400, lưu vào `Map<UUID, ScheduledTask> kuramaTasks`
  để `/naruto stop` huỷ sớm được).
- **Kích hoạt:** Title dòng lớn **"九喇嘛モード"**, subtitle **"Kurama Chakra
  Mode"** + áp dụng **Ultimate Treatment (mục 0.6)** đầy đủ.
- **Buff (duy trì suốt 120s):** Strength V, Speed V, Resistance V, Jump
  Boost III, Night Vision.
- **Hiệu ứng liên tục** (`player.getScheduler().runAtFixedRate`):
  `Particle.FLAME` + `Particle.END_ROD` xen kẽ, cộng `Particle.DUST`
  (`new DustOptions(Color.fromRGB(255, 170, 0), 1.5f)` — vàng cam) xoay
  quanh player liên tục làm aura (dùng lại `spawnRing()` pattern của
  SixEyes).
- **Đặc quyền:** huỷ `EntityDamageEvent` khi `cause == FALL` và Kurama đang
  active; áp thêm `PotionEffectType.REGENERATION` (đề xuất ampl. 1) suốt
  thời gian active cho "hồi máu nhanh hơn bình thường".

### 5.5.2. Baryon Mode (重粒子モード)
`/naruto baryon`

- **Yêu cầu:** tối thiểu 8B chakra, trừ thẳng 8B khi bật (cùng cách hiểu như
  Kurama). Bật Baryon tự tắt Kurama nếu đang active.
- **Thời gian:** đúng 60 giây, tự tắt khi hết giờ (cùng cơ chế Kurama, tick
  1200, `Map<UUID, ScheduledTask> baryonTasks`).
- **Kích hoạt:** Title dòng lớn **"重粒子モード"**, subtitle **"Baryon Mode"**
  + **Ultimate Treatment (mục 0.6)** + **Server Broadcast (mục 0.7)** — mode
  mạnh nhất plugin nên particle/sound nên đậm nhất trong toàn bộ file này.
- **Buff:** Strength X, Speed X, Resistance X, Jump Boost V.
- **Hiệu ứng liên tục:** aura đỏ cam (`DustOptions(Color.fromRGB(255, 60, 0),
  2.0f)`) + `Particle.FLAME` + `Particle.SOUL_FIRE_FLAME` + `Particle.END_ROD`,
  dày hơn Kurama.
- **Đặc quyền:**
  - Không nhận knockback — `EntityKnockbackByEntityEvent` (Paper API),
    `setCancelled(true)` khi nạn nhân đang Baryon.
  - Không nhận fall damage — giống Kurama.
  - Miễn nhiễm hiệu ứng làm chậm — listener `EntityPotionEffectEvent`, nếu
    entity đang Baryon và effect mới là `SLOWNESS` → `setCancelled(true)`.
- **Nội tại — mỗi đòn cận chiến trúng 1 player khi đang Baryon:**
  1. Trừ **250,000,000 Chakra** của mục tiêu — *chỉ áp dụng nếu mục tiêu có
     chakra được track (tức cũng là 1 trong 2 tài khoản whitelist); đánh
     người chơi thường thì bỏ qua bước này, chỉ áp 2 hiệu ứng dưới.*
  2. Áp **Wither III trong 5 giây** lên mục tiêu.
  3. Gọi lại hàm "rung màn hình" ở mục 0.6 tại vị trí va chạm.
  Hiện thực trong `EntityDamageByEntityEvent` (ưu tiên HIGH), check attacker
  đang Baryon + đòn là melee (không phải projectile).

### 5.5.3. Nâng cấp Sharingan — Genjutsu khi nhìn liên tục 3 giây
Mở rộng cơ chế "nhìn → đứng im" đã có ở mục 4. Thêm
`Map<UUID, LookStreak> lookStreaks` (mỗi `LookStreak` giữ `targetUUID` + số
tick đang nhìn liên tục), cập nhật trong CÙNG vòng lặp raycast đã có ở mục 4:

- Vẫn nhìn đúng target như tick trước → tăng streak.
- Đổi target hoặc nhìn chỗ khác dù chỉ 1 tick → reset streak về 0.
- Streak chạm **60 tick (3 giây)** → kích hoạt genjutsu lên nạn nhân, rồi
  reset streak về 0 ngay (phải nhìn liên tục lại từ đầu mới trigger lần sau).

Hiệu ứng genjutsu lên nạn nhân (5 giây, không refresh):
- Title dòng lớn **"幻術"**, subtitle **"Bạn đã bị ảo thuật"**.
- `Blindness` II (100 tick).
- `Slowness` 255 (100 tick).
- Âm thanh Sharingan (`Sound.ENTITY_ENDERMAN_STARE`, dùng lại mục 4).

### 5.5.4. Nâng cấp Susanoo — thay thế đề xuất ban đầu ở mục 4
Kích hoạt: **Server Broadcast (mục 0.7)** ngay khi cast `/naruto susanoo`.
Buff đầy đủ khi Susanoo active (60 giây hoặc tới khi `/naruto stop`):
- **Strength V**, **Knockback Resistance 100%**
  (`Attribute.GENERIC_KNOCKBACK_RESISTANCE` set 1.0).
- **Giảm 90% sát thương nhận vào** — KHÔNG dùng potion Resistance (chỉ có
  mốc 20%/level, không ra đúng 90%) mà dùng listener `EntityDamageEvent`
  ưu tiên LOW: nếu nạn nhân đang Susanoo → `setDamage(getDamage() * 0.1)`.

**Kỹ năng chủ động — mỗi đòn cận chiến khi đang Susanoo:** gây thêm sát
thương AOE bán kính 10 block quanh **vị trí nạn nhân bị đánh trúng** (loại
trừ chính caster) + hất văng (velocity) toàn bộ entity trong bán kính đó —
hiện thực trong cùng `EntityDamageByEntityEvent` đã bắt đòn đánh chính.

**Hiệu ứng liên tục khi active:** khung xương chakra tím lớn bao quanh
player (particle `Particle.SOUL`/`Particle.WITCH`, ghép nhiều
`spawnRing()` ở bán kính/độ cao khác nhau để tạo hình lồng ngực), vòng
particle xoay liên tục quanh player, phát âm thanh Susanoo mỗi 5 giây
(100 tick) qua `runAtFixedRate` riêng.

---

## 5.6. God Mode (Admin)

`/naruto god` — toggle bật/tắt (gọi lại lần nữa hoặc `/naruto stop` để tắt).
Chỉ 2 tài khoản whitelist gọi được. Cờ độc lập `Set<UUID> godModePlayers` —
KHÔNG nằm trong enum `Transform`, có thể bật cùng lúc với Kurama/Baryon/
dojutsu/clan bất kỳ, không giới hạn thời gian.

- **Chakra vô hạn + bỏ qua mọi chi phí:** mọi hàm trừ chakra kiểm tra
  `godMode` TRƯỚC — nếu đang bật thì bỏ qua toàn bộ bước kiểm tra/trừ chakra
  (skip logic thật, không chỉ hiện số lớn). BossBar có thể hiện cố định
  100% hoặc text "∞" tuỳ bạn.
- **Miễn nhiễm mọi sát thương:** `EntityDamageEvent`, nếu nạn nhân đang God
  Mode → `setCancelled(true)` với MỌI cause (fall, fire, void, người khác
  đánh...) — mạnh hơn các miễn trừ riêng lẻ của Kurama/Baryon.
- **Không thể bị knockback:** `EntityKnockbackByEntityEvent`,
  `setCancelled(true)` khi nạn nhân đang God Mode.
- **Kích hoạt:** Title dòng lớn **"神"**. *(Bạn không nêu subtitle — mình đề
  xuất thêm "(God Mode — Bất Tử)" cho khớp style toàn file, bỏ được nếu chỉ
  muốn đúng 1 chữ Hán.)* KHÔNG nằm trong danh sách Server Broadcast (mục
  0.7) nên không cần thông báo toàn server khi bật.

---

## 6. Menu GUI

Theo pattern của **SixEyesPlugin's `AbilityMenu`** (mạnh hơn pattern cũ của
PMNTT): `implements Listener` trực tiếp, track inventory đang mở bằng
`Set<Inventory>` (`WeakHashMap`-based), route click theo **slot index** (không
so khớp display name như PMNTTMenu — cách đó dễ vỡ khi đổi tên item), dispatch
hành động qua `player.getScheduler().run(...)`.

Cấu trúc — 1 hub + 3 sub-menu (nội dung nhiều, không nhét vừa 1 màn hình):

- `/naruto menu` → **Hub** (27 slot): nút "Chọn Tộc", "Dojutsu", "Jutsu",
  "Trạng thái" (hiện tộc/dojutsu/chakra hiện tại), "Đóng".
- **Menu Tộc** (27 slot): 7 icon tộc + nút Back.
- **Menu Dojutsu** (27 slot): Sharingan / Mangekyou (khoá nếu chưa có
  Sharingan — hiện item xám + lore "Yêu cầu: Sharingan", giống cách Purple
  yêu cầu Blue+Red trong SixEyes) / Byakugan / Rinnegan, mỗi ô hiện trạng
  thái BẬT/TẮT như `makeToggleItem()`, + Back.
- **Menu Jutsu** (36 slot đủ chỗ cho 10 jutsu): 10 icon theo hệ (Katon đỏ,
  Raiton vàng, Suiton xanh dương, Fuuton trắng/xanh lá, Doton nâu), + Back.

---

## 7. Bảng lệnh đầy đủ

```
/naruto                          → mở menu (không args, giống /pmntt mở luôn skill mặc định — 
                                     nhưng vì Naruto không có "skill mặc định" nên mở menu hợp lý hơn)
/naruto menu
/naruto clan <uchiha|hyuga|uzumaki|senju|nara|akimichi|yamanaka>
/naruto dojutsu <sharingan|mangekyou|byakugan|rinnegan|none>
/naruto amaterasu
/naruto susanoo
/naruto shinra
/naruto meteor
/naruto chibaku
/naruto goukakyuu
/naruto housenka
/naruto chidori
/naruto kirin
/naruto suiryuudan
/naruto phongnhan
/naruto tuongdat
/naruto kurama
/naruto baryon
/naruto god
/naruto stop        → huỷ Amaterasu/Tường Đất đang tồn tại, tắt sớm
                       Kurama/Baryon/Susanoo/God Mode nếu đang active, tắt dojutsu về NONE
/naruto status       → hiện tộc, dojutsu, chakra hiện tại
```

---

## 8. Việc cần làm khi code (checklist cho AI)

1. `NarutoPlugin.onEnable()`: đăng ký listener, command, khởi tạo Chakra=max
   **chỉ cho player online nằm trong whitelist** (`isNaruto(player)`), bật
   vòng lặp `GlobalRegionScheduler` cho regen + bossbar + look-detection
   (mọi vòng lặp đều lọc qua `isNaruto()` trước khi xử lý từng player).
2. `onDisable()`: cancel toàn bộ `ScheduledTask` đang lưu (amaterasu, tường
   đất, kurama, baryon, v.v.), giống `cancelAllTasks()`.
3. `PlayerQuitEvent`: cleanup toàn bộ state + task của player đó (giống
   `cleanupPlayer()` của SixEyes).
4. `PlayerJoinEvent`: nếu `isNaruto(player)` → set Chakra = max, dojutsu =
   NONE, hiện bossbar; nếu KHÔNG → không tạo entry gì cả (xem "Admin
   Override" ở mục 0.1).
5. Mọi damage tự viết phải nhân hệ số buff tộc (Uchiha) TRƯỚC khi gọi
   `.damage()`.

---

## 9. Giả định cần bạn xác nhận lại

Mình đã tự quyết vài chỗ đề bài không nói rõ — đọc qua, sai chỗ nào thì sửa
trước khi đưa cho AI code:

- **"10B"** = 10,000,000,000 (10 tỷ) — khớp với việc 2 plugin cũ đã dùng số
  cực lớn (damage 120, phạm vi 5000 block) nên mình tự tin đây đúng ý bạn.
- **"Chịu hồi thiên thạch"** (Rinnegan) — mình đọc là **"Triệu hồi thiên
  thạch"** (typo), tách thành 1 kỹ năng Meteor riêng ngoài Chibaku Tensei.
  Nếu ý bạn khác thì sửa lại mục Rinnegan.
- **4 tộc chưa có buff** (Senju/Nara/Akimichi/Yamanaka) — mình đề xuất buff
  theo tinh thần nguyên tác, đổi thoải mái ở bảng mục 3.
- **Dojutsu chọn 1 cái tại 1 thời điểm** (không bật đồng thời 4 cái) — nếu bạn
  muốn bật độc lập từng cái (giống Infinity/Immortal của SixEyes là 2 toggle
  riêng biệt) thì nói lại, đổi model dễ.
- **Tộc chọn lại tự do, không khoá vĩnh viễn** — nếu muốn chọn 1 lần rồi khoá
  luôn (như class RPG thật) thì nói lại.
- **Glowing hiện cho cả server thấy** (Sharingan/Byakugan x-ray) vì không có
  ProtocolLib — nếu bạn muốn hiệu ứng CHỈ caster thấy, cần thêm dependency
  ProtocolLib/PacketEvents, mình có thể viết prompt riêng cho phần đó.
- **Susanoo** chỉ có yêu cầu hiện chữ — mình thêm buff Resistance+Strength
  cho đỡ trống, bỏ được nếu bạn chỉ muốn hiệu ứng hình ảnh.
- **"Yêu cầu tối thiểu X chakra"** (Kurama/Baryon, mục 5.5) — mình hiểu là
  chi phí kích hoạt (trừ thẳng khi bật), không phải ngưỡng phải giữ suốt
  thời gian active.
- **AOE khi đánh của Susanoo (10 block, mục 5.5.4)** — mình cho tâm nổ là vị
  trí nạn nhân bị đánh trúng, không phải vị trí caster.
- **Trừ chakra nội tại của Baryon (mục 5.5.2)** — chỉ trừ được nếu mục tiêu
  cũng có chakra được track (tức cũng là 1 trong 2 tài khoản whitelist);
  đánh người chơi thường thì bỏ qua phần trừ chakra.
- **Kurama và Baryon loại trừ lẫn nhau** — nói lại nếu bạn muốn cho phép bật
  đồng thời cả 2.
- **God Mode** (mục 5.6) — mình để là toggle không giới hạn thời gian (giống
  bất tử của `/gamemode creative`), độc lập với Kurama/Baryon/dojutsu nên bật
  chung thoải mái. Subtitle "(God Mode — Bất Tử)" là mình tự thêm cho khớp
  style toàn file, bạn chỉ nêu đúng chữ "神".
- Với "Admin Override" mới ở mục 0.1: chakra giờ **chỉ tồn tại cho 2 tài
  khoản whitelist** — điều này giờ đã chắc chắn, không còn là giả định của
  mình như bản trước (liên quan trực tiếp tới cách nội tại Baryon xử lý mục
  tiêu ngoài whitelist ở mục 5.5.2).
