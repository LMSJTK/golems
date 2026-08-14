# Golems

A Fabric mod for Minecraft Java that adds golems which do things other than punch.

Vanilla gives you three golems — iron, snow, and copper — and two of them fight. This
adds six more built around jobs: gardening, trading, item production, area buffs, and
one that picks the other side of the villager/undead conflict entirely.

## The golems

Each is built the vanilla way: stack the body blocks in a T and cap it with a carved
pumpkin (a jack o'lantern works too).

```
     P          P = carved pumpkin
    BBB         B = the golem's material
     B
```

| Golem | Built from | What it does | Repair item |
|---|---|---|---|
| **Wooden** | Any logs | Plants saplings and flowers. Picks up any that are dropped near it, carries up to 8 stacks, and walks to any spot where they'll grow. Hand it saplings by right-clicking. | Oak planks |
| **Emerald** | Emerald blocks | Trades. Right-click for the normal villager trade screen; it draws 5 offers from a pool of 10 and restocks every 10 minutes. | Emerald |
| **Obsidian** | Obsidian | The inverted iron golem — hunts villagers, wandering traders and iron golems, and ignores zombies and skeletons (which ignore it right back). Fire-immune. | Obsidian |
| **Golden** | Gold blocks | Drops a golden nugget every 5–10 minutes, the way a chicken lays eggs. | Gold ingot |
| **Diamond** | Diamond blocks | A heavier iron golem: 120 HP, 14 damage, and it attacks hostile mobs. | Diamond |
| **Lapis** | Lapis blocks | A walking beacon — pulses Haste and Regeneration onto players within 8 blocks. | Lapis lazuli |

Diamond and Lapis weren't on your list; they're there because they exercise two systems
the first four don't (combat tuning and area effects), which makes them useful templates
for whatever you add next.

Every golem heals when you right-click it with its repair item, defends itself when
attacked, and drops its material when killed. Spawn eggs for all six are in a **Golems**
creative tab.

## Building it

Requires JDK 21.

```sh
./gradlew build          # jar lands in build/libs/
./gradlew runClient      # launch a dev client
```

> **Heads up — this has not been compiled yet.** It was written in a sandbox with no
> access to the Fabric, Mojang or Gradle plugin Maven repositories, so `./gradlew build`
> has never run against it. The Java parses cleanly and the APIs are the current 1.21.x
> ones, but expect to fix a few signatures on your first build. See the next section for
> exactly where to look.

## If the first build fails

Minecraft's internals move between point releases, and a handful of things here sit
right on top of the parts that move most. In rough order of likelihood:

1. **`gradle.properties` versions.** Check `minecraft_version`, `yarn_mappings`,
   `loader_version` and `fabric_version` against <https://fabricmc.net/develop/> for your
   exact Minecraft version. This is the most likely failure and the easiest fix.
2. **`EmeraldGolemEntity`** — the `Merchant` interface. Method names and the exact
   argument list of `PlayerEntity#sendTradeOffers` have both shifted before. If a method
   is unimplemented or has the wrong signature, compare against `MerchantEntity` in the
   decompiled sources your IDE shows.
3. **`readCustomData` / `writeCustomData`** (golden, emerald, wooden golems). These use
   the `ReadView`/`WriteView` storage API introduced in 1.21.5. On 1.21.4 or earlier they
   are `readCustomDataFromNbt(NbtCompound)` / `writeCustomDataToNbt(NbtCompound)`.
4. **`GolemEntityRenderer`** — the render-state API (1.21.2+). On older versions,
   `MobEntityRenderer` takes two type parameters instead of three and `getTexture` takes
   the entity rather than a render state.
5. **`EntityAttributes.MAX_HEALTH`** etc. Renamed from `GENERIC_MAX_HEALTH` in 1.21.2.
6. **Spawn egg colours.** `assets/golems/items/*.json` carries the tints, which is the
   1.21.4+ arrangement. Before that, colours were two ints passed to the `SpawnEggItem`
   constructor and the models lived in `assets/golems/models/item/`.
7. **`AbstractGolemEntity#tryAttack`** — gained its `ServerWorld` first parameter in
   1.21.5.

## Known limitations

- **Dispensers don't build golems.** Construction is driven off Fabric's
  `UseBlockCallback`, which only fires for a player placing the pumpkin by hand. A
  pumpkin placed by a dispenser or shoved into place by a piston won't trigger it.
  Vanilla iron and snow golems still work either way — only this mod's golems are
  affected. Fixing it properly means a mixin into `CarvedPumpkinBlock`; the mod is
  currently mixin-free, which is why it isn't done that way.
- **Placeholder textures.** The six entity textures are generated flat colours with a bit
  of grain, not hand-drawn pixel art. They're in the right format and UV layout
  (128×128, iron golem layout), so dropping real art over them is a straight file
  replacement — no code changes.
- **Iron golems don't pre-emptively fight back.** An obsidian golem will attack an iron
  golem, and the iron golem retaliates once hit, but it won't start the fight itself.

## Configuration

First launch writes `config/golems.json`. Values are read at startup, so restart after
editing. Notable knobs:

```jsonc
{
  // The obsidian golem's whole target list is toggleable.
  "obsidianGolemAttacksVillagers": true,
  "obsidianGolemAttacksIronGolems": true,
  "obsidianGolemAttacksTraders": true,
  "obsidianGolemAttacksPlayers": false,      // turn on for a genuinely hostile golem
  "obsidianGolemAttacksHostileMobs": false,  // turn on to break its truce with the undead

  "goldenGolemMinNuggetDelay": 6000,         // ticks
  "goldenGolemMaxNuggetDelay": 12000,
  "woodenGolemPlantRange": 12,               // blocks
  "emeraldGolemTradeCount": 5,
  "lapisGolemAuraRadius": 8.0,
  "golemConstructionEnabled": true           // false = spawn eggs only
}
```

## Adding another golem

The base class carries the walk, the footstep sounds, the swing animation, self-defence
and click-to-repair, so a plain golem is a short file. Four steps:

1. **Entity** — extend `AbstractGolemEntity` in `com.golems.entity`, supply a static
   `createAttributes()` and a `getRepairItem()`, and override `initGoals()` or
   `tickMovement()` for whatever makes it interesting.
2. **Register** — one constant in `ModEntities`, one line in `ModEntities.register()`,
   one spawn egg in `ModItems`.
3. **Build recipe** — add a `GolemRecipe` to the list in `GolemConstruction` (or call
   `GolemConstruction.addRecipe` from your own init if you're extending from outside).
4. **Assets** — a 128×128 texture at
   `assets/golems/textures/entity/<name>.png`, a renderer line in `GolemsClient`, lang
   entries, a spawn egg model in `assets/golems/items/`, and a loot table in
   `data/golems/loot_table/entities/`.

Where the interesting code lives:

- `entity/WoodenGolemEntity.java` + `entity/ai/PlantSaplingsGoal.java` — carrying items
  and placing blocks from a goal.
- `entity/EmeraldGolemEntity.java` — implementing `Merchant` on something that isn't a
  villager.
- `entity/ObsidianGolemEntity.java` — building a target list from config.
- `construction/GolemConstruction.java` — the pumpkin pattern matcher.

## Ideas not built yet

Redstone golem that powers adjacent blocks when it spots a hostile; prismarine golem that
swims and fights drowned; coal golem that feeds nearby furnaces; amethyst golem that
tosses buds. The first two need real work (redstone emission from an entity, aquatic
navigation); the last two fit the existing patterns almost exactly.

## License

MIT.
