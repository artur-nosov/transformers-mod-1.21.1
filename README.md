# Transformers Mod (Minecraft 1.21.1 NeoForge)

A faithful port of the classic Minecraft 1.7.10 **Transformers Mod** to **Minecraft 1.21.1 (NeoForge)**, including armor suits, transformation vehicle modes, Ground Bridge teleportation portal, Energon machinery, mobs, custom 3D item/entity models, and modern enhancements.

## Repository Branches

- **`main` (`v1.0-classic`)**: Pure classic 1.7.10 port baseline for Minecraft 1.21.1 without custom additions. Use this branch or tag if you want the authentic classic mod experience or need to revert custom additions.
- **`custom-features`**: Builds on top of `main` with custom gameplay enhancements as separate commits:
  1. Ground Bridge coordinate bookmarks (`#6`)
  2. Unique active ultimate abilities for all 6 Transformer suits (`#5`)
  3. Energon Suit Overcharge from Energy Columns & Power Canisters (`#4`)
  4. Cybertronian Protoform Pod meteors & Orbital Beacon (`#3`)
  5. Interactive 5x5 Assembly Table Recipe Guide with search, craftability filter & auto-fill (`#1`)
- **`feature/gestalt`**: Adds the **Omega Primus** Gestalt Combiner (~7.5–8 blocks tall) built on top of `custom-features`:
  - Hybrid combining via **`Enigma of Combination`** (live attraction & NBT-safe merging of up to 4 `TransformerEntity` mobs) or solo **`Gestalt Core`** (powered by `Power Canister` EmB / `Energy Column`).
  - Articulated 3D `OmegaPrimusModel` with glowing visor, shoulder sensor, windshield knee, and blazing Red Energon Blade.
  - Combat & Co-op: AOE Energon Blade cleave (LMB), Seismic Slam & footsteps, Dual-Shoulder Barrage (`V`), `Omega Annihilation` plasma beam (`R`), Titan HUD, and up to 4 Co-op turret gunners (`Shift + Right-Click` or `X` near Omega Primus).

## Classic Features (`main` / `v1.0-classic`)

- **6 Transformer Suits**: Cloudtrap, Purgatory, Skydive, Subzero, Vurp, and Wraith (each with custom 3D armor & vehicle forms, vehicle animations, and suit-specific weapons/tools).
- **Ground Bridge**: Multi-block portal ring + Control Panel GUI (coordinates, dimension selector, activation lever) + handheld Ground Bridge Remote Controller.
- **Energon Tech**: Energon Ore/Crystals (Red & Blue), Energon Extractor, Transmitter, Receiver, Storage, Energon Alloy / Transformium blocks, Display Pillars, Assembly Table, and Cybertronium crafting progression.
- **Transformers Mob** & spawn eggs, custom 3D held weapon models, authentic 1.7.10-inspired textures, and Ukrainian (`uk_ua`) + English (`en_us`) localizations.

## Controls

- `C` — Transform between Robot mode and Vehicle mode
- `V` — Nitro / Jetpack boost (in vehicle mode)
- `G` — Stealth / Vehicle secondary mode
- `R` — Suit Ultimate Ability *(available on `custom-features`)*
- `X` — Combine / Separate **Omega Primus** Gestalt or Co-op Gunner link *(available on `feature/gestalt`)*

## Building

Requires **JDK 21** (e.g., Eclipse Temurin 21):

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-21"
.\gradlew.bat build --no-configuration-cache
```

The built mod JAR will be in `build/libs/`.
