# Naruto (Folia Plugin)

A **Naruto-themed** ability plugin for Minecraft **Folia 1.21.11** (Java 21) featuring a Chakra system, clans, dojutsu, jutsus, transformations, and custom dimension generators.

## Features

- **Chakra System**: Configurable chakra pool with regeneration, BossBar tracking, and anti-spam cooldowns.
- **Clans (`8`)**: Passive bonuses for **Uchiha**, **Uzumaki**, **Hyuga**, **Senju**, **Nara**, **Akimichi**, **Yamanaka**, and **Sabaku**.
- **Dojutsu**:
  - **Sharingan**: Dodge chance and stare-based Genjutsu.
  - **Byakugan**: Entity scanning within a configurable radius.
- **Jutsu Arsenal (`20+`)**: Goukakyuu, Housenka, Suiryuudan, Phong Nhan, Doton Wall (with block restoration), Chidori, Shinra Tensei, Amaterasu, Susanoo, Kirin, Meteor, Chibaku Tensei, Izanagi, Izanami, Hiraishin, Night Guy, Limbo, Truth-Seeking Balls, Sand Coffin, Kotoamatsukami, plus Gamabunta & Gedo Mazo summons.
- **Transformations**: Kurama Mode, Baryon Mode (chakra drain + Wither), and Susanoo.
- **Custom Dimensions**: Dedicated `KamuiChunkGenerator` and `TsukuyomiChunkGenerator`.
- **Folia-Safe**: Uses Folia-compatible scheduling (`folia-supported: true`).

## Commands & Permissions

| Command | Alias | Description | Permission |
| --- | --- | --- | --- |
| `/naruto [menu\|clan\|dojutsu\|<jutsu>\|stop\|status]` | `/shinobi` | Main Naruto plugin command | `naruto.use` (default: `op`) |

## Build

Requires **Java 21** and **Maven**:

```bash
mvn clean package
```

Drop the generated JAR from `target/` into your Folia `plugins/` folder.

## License

Released under the [MIT License](LICENSE).
