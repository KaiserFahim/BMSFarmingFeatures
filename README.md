# BMS Farming Features

Configurable integration of CustomCrops basic farming equipment with the 12 Playbox crop definitions on Paper 26.2. The controller uses native CustomCrops mechanics; it adds no repeating inventory scans, crop scans, or custom ticking tasks.

## Included

- Three finite-water sprinkler tiers that water existing Playbox pots.
- Greenhouse glass, crows and scarecrow protection, and a soil surveyor.
- Out-of-season death rules that respect each crop's existing seasons and greenhouse protection. Banana remains an all-season crop.
- Original fertilizer artwork applied to the existing 15 `playbox_custom_crops` fertilizer IDs. Existing crafting recipes and item IDs remain intact.
- A PixelProfiler farming equipment page with guarded purchases and real custom-item icons.
- Playbox pot appearance and existing growth/harvest settings remain intact.

## Dependencies

Paper 26.2, Java 25, CustomCrops 3.6.58, ItemsAdder, and PixelProfiler. CustomCrafting remains responsible for the existing fertilizer crafting recipes. Dependency JARs and paid Playbox artwork are not redistributed.

The integration ZIP is a BMS-specific reference snapshot. Back up your server before merging it. It contains configuration for the existing Playbox setup, not the paid Playbox models and textures. Do not overwrite another server's crop definitions blindly.

## Owner controls

Edit `plugins/BMSFarmingFeatures/config.yml`, then run `/bmsfarming reload` as an administrator. Set `enabled: false` to disable all managed features, or set any `features.<name>.enabled` to false:

- `sprinklers`: pauses work and blocks placement/use, while retaining definitions and placed objects.
- `greenhouse`: disables native greenhouse protection.
- `crows`: disables attacks on the 12 managed crops.
- `scarecrows`: disables native scarecrow protection.
- `soil-surveyor`: disables its pot inspection action.
- `seasonal-death`: disables the managed seasonal-death rules.
- `fertilizer-icons`: restores the vanilla images. Switching imagery starts an ItemsAdder pack rebuild; clients need the updated pack.

The central file also controls crow chance, protection range, greenhouse height, water capacities, bucket refill amounts, seasonal-death delay, shop prices, and shop purchasing. Native definitions remain available for advanced editing; the controller manages only its documented fields. An icon change requires finishing the pack build and distributing that updated pack to players.

`/bmsfarming status` lists switches. `/bmsfarming selftest` checks that the managed definitions and custom items are present. Permission: `bmsfarming.admin` (operator by default). Changed native files receive timestamped backups under the plugin's `backups` directory.

## Using the equipment

- Primitive sprinkler: the four adjacent pots; capacity 8.
- Quality sprinkler: 3x3 area; capacity 16.
- Modern sprinkler: 5x5 area; capacity 32.
- A water bucket adds 8 stored water, capped by capacity; bottles and the existing watering can can also refill sprinklers.
- Greenhouse glass must be directly above the crop, within 5 blocks by default. It is a roof check, not protection for every crop merely near one glass block.
- Scarecrows protect a horizontal range of 7 and a vertical difference of 1 by default.
- Hold the soil surveyor and right-click a Playbox pot to inspect water and fertilizer duration.
- Outdoor crops can die outside their configured seasons; greenhouse coverage prevents seasonal death. Crow attacks are configured separately.

## Build

With JDK 25 and Maven, run `mvn package`. The build uses the Paper API as a provided dependency. The plugin JAR is generated in `target/`.

## Assets and license

The original basic models/textures come from Xiao-MoMi's [Custom-Crops Basic Pack](https://github.com/Xiao-MoMi/Custom-Crops/blob/main/CustomCrops_3.6_Basic_Pack.zip). They are supplied without artistic alteration; fertilizer model references are adapted to existing item IDs. The GPL-3.0 license and upstream credit are retained. Paid Playbox art is not included.

The scanner record states the exact JAR hash and the result of the requested [Trojan Scanner](https://trojan-scanner.ajg0702.us/). That website checks the particular `l/M/x` signature, not every possible form of malware.


Shop layout: Custom Farming now contains the six equipment products directly alongside the existing pots, watering can, guide and 12 seeds. There is no separate Farming Equipment button. The combined menu uses the internal path `market/farming_equipment` so the controller continues synchronizing prices, icons and feature switches.
