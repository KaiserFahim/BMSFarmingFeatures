# Validation

Isolated Paper 26.2 build 129 with the installed CustomCrops 3.6.58, ItemsAdder 5.0.0-beta-5, and the existing CustomCrafting build. No production worlds or player data were used.

[05:57:05 INFO]: [FarmingIntegrationAudit] Native conditions PASS: all 12 crops survive suitable seasons; unsuitable outdoor seasons detected; greenhouse protection works.
[05:57:05 INFO]: [FarmingIntegrationAudit] Native crow protection PASS: guaranteed attack succeeds unprotected and is blocked by a nearby scarecrow.
[05:57:06 INFO]: [FarmingIntegrationAudit] Native watering PASS: actual sprinkler tick watered Playbox pot and consumed one water.
[05:57:06 INFO]: [FarmingIntegrationAudit] Disable switches PASS: native greenhouse/scarecrow protection off; crow/death rules off; sprinkler placement/work blocked; placed sprinkler and pot retained.
[05:57:07 INFO]: [FarmingIntegrationAudit] FARMING AUDIT PASS: 12 seasonal/greenhouse checks; crow/scarecrow protection; 3 native sprinklers; real Playbox watering; reversible switches; existing placed equipment retained; 15 fertilizer IDs and recipe-book entries preserved; icon off/on mappings verified.

The supplied 15 PNGs were verified byte-for-byte against the upstream basic pack. Existing crop growth and harvest configurations were compared before/after; only the requested death rules were added. Fertilizer metadata and recipes were retained; only resource references changed.

Live BMS New verification completed after deployment:
- Server running after restart; farming self-test PASS.
- Updated resource pack downloaded successfully in Minecraft 26.2.
- All six farming equipment shop icons rendered correctly.
- Primitive Sprinkler purchase charged exactly $3,000 and delivered its custom item.
- Test item removed and $3,000 refunded; original balance restored exactly.
- Existing forge self-test also passed after deployment.

Performance scope: the helper adds no repeating tasks, inventory repair loops, or crop scans. Native crop and sprinkler scheduling remains in CustomCrops. No controlled before/after FPS benchmark was performed.
