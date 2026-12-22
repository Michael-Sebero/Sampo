[![Java 8](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/java8_vector.svg)](https://adoptium.net/temurin/releases/?version=8)
[![Gradle](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)
[![Forge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/forge_vector.svg)](http://files.minecraftforge.net/maven/net/minecraftforge/forge/index_1.12.2.html)

# Sampo

Sampo is Alfheim, Valkyrie and Red Core in one Minecraft 1.12.2 mod (Forge and Cleanroom), plus colored block light
rendered through Embeddium Legacy.

## Requirements

- Minecraft 1.12.2 with Forge or Cleanroom
- [MixinBooter](https://github.com/CleanroomMC/MixinBooter) 11.8 or newer on Forge (Cleanroom has it built in)
- Embeddium Legacy, on the client

Do not install Alfheim, Valkyrie or Red Core next to Sampo: it already contains them, and refuses to start if it finds
them. OptiFine is not supported.

## Colored lighting

Block light takes the color of the block that gives it off. Sampo works out each light source's color in this order:

1. A color set in the config (`emitterColors`).
2. A built-in color for vanilla blocks (redstone torches are red, portals purple, lava orange, and so on).
3. A color word in the block's name or block state: `red_lamp` glows red, a `light_blue` lantern glows light blue, and
   dyed blocks use their dye color.
4. The block's own textures: the dominant hue among its brightest, most saturated pixels. Glowing warm colors (red,
   orange, yellow) come first even when they cover less of the block, so glow berries give off orange light, not green.
5. White.

Stained glass and other colored see-through blocks tint the light passing through them. Colors mix where lights meet.

Colored lighting is client-side only and works in multiplayer. It is turned off while a shader pack is active, since
the pack draws the terrain itself. Entities, items and particles are lit as in vanilla.

All of this can be configured in `config/sampo/colored_lighting.cfg` or in game. Entries look like
`modid:block=#RRGGBB` or `modid:block[prop=value]=#RRGGBB`; a color word such as `red` works in place of the hex
code, and `none` turns a filter off.

## What is included

### Valkyrie

Client tweaks: zoom, leaf culling, faster model rendering, a custom window title and icon, a higher-precision depth
buffer, and the [MC-67532](https://bugs.mojang.com/browse/MC-67532) hotbar fix (with fixes for AppleSkin, Mantle,
Overloaded Armor Bar and TinyInv). Its config is `config/sampo/valkyrie.cfg`.

Valkyrie's cloud renderer, fog settings, wireframe debug keys and terrain rendering changes are left out: Embeddium
Legacy covers those.

### Rendering fixes

Sampo fixes these vanilla bugs on the client. Each one can be turned off in `config/sampo/bug_fixes.cfg` (takes
effect after a restart):

- [MC-31681](https://bugs.mojang.com/browse/MC-31681), [MC-118971](https://bugs.mojang.com/browse/MC-118971): fog and
  the sky darken when the camera is indoors, under trees or inside a block (below 32 chunks of render distance).
- [MC-123654](https://bugs.mojang.com/browse/MC-123654): no sky, sun, moon, stars or clouds below 4 chunks of render
  distance.
- [MC-41822](https://bugs.mojang.com/browse/MC-41822): black squares and triangles in the End sky at low render
  distances.
- [MC-79867](https://bugs.mojang.com/browse/MC-79867): guardian beams make nearby entities look too bright.
- [MC-69696](https://bugs.mojang.com/browse/MC-69696): fire on burning spiders and endermen is too dark.
- [MC-108003](https://bugs.mojang.com/browse/MC-108003): experience orbs turn dark when seen from above or below.
- [MC-4544](https://bugs.mojang.com/browse/MC-4544): firework flashes are too dark.
- [MC-75465](https://bugs.mojang.com/browse/MC-75465): the darkness vignette doesn't follow the light level while the
  HUD is hidden.

Forge already fixes [MC-51150](https://bugs.mojang.com/browse/MC-51150) and
[MC-58177](https://bugs.mojang.com/browse/MC-58177). Alfheim's fixes are listed below; Embeddium Legacy handles terrain
rendering (smooth lighting, culling).

### Red Core

The library Alfheim and Valkyrie are built on.

### Alfheim

Alfheim is a fork *(or a rewrite depending on your views on the [ship of Theseus](https://en.wikipedia.org/wiki/Ship_of_Theseus))* of [Hesperus] which is a fork of [Phosphor].

#### What benefit does this have over [Phosphor]/[Hesperus]?

Alfheim aims to be compatible in all scenarios, and if for any reasons something is fundamentally incompatible, a warning will tell you what is happening instead of crashing with hardly any information.

Alfheim also has a lot of optimizations of all sizes over [Phosphor]/[Hesperus].
For example the lighting engine deduplicates the lighting updates, meaning that if multiple updates are made to the same block, only one calculation is performed.

There is also client side optimizations, [Phosphor]/[Hesperus] unnecessarily forces lights to be updated before each frame which Alfheim doesn't.
On the same note, Alfheim also stop processing light updates when the game is paused.
The processing of light updates is also much faster by using the same high speed deduplicated queue as the lighting engine.

There is probably a lot more optimizations that I haven't listed here, but these are great examples.

Alfheim also fixes more vanilla lighting issues than [Phosphor]/[Hesperus], here is a list of all fixes and where they come from:

Fixed in [Phosphor]/[Hesperus]:
- [MC-3329](https://bugs.mojang.com/browse/MC-3329)
- [MC-102162](https://bugs.mojang.com/browse/MC-102162)
- [MC-116690](https://bugs.mojang.com/browse/MC-116690)
- [MC-117067](https://bugs.mojang.com/browse/MC-117067)
- [MC-117094](https://bugs.mojang.com/browse/MC-117094)

Fixed in Alfheim:
- [MC-92](https://bugs.mojang.com/browse/MC-92)
- [MC-50734](https://bugs.mojang.com/browse/MC-50734)
- [MC-80966](https://bugs.mojang.com/browse/MC-80966)
- [MC-95515](https://bugs.mojang.com/browse/MC-95515)
- [MC-104532](https://bugs.mojang.com/browse/MC-104532)
- [MC-249343](https://bugs.mojang.com/browse/MC-249343)

#### Why not just PR to [Hesperus]? 

Fair question, the reason is simple, Alfheim compared to [Hesperus] isn't just a fork to fix bugs, it is my continuation of it.
And as seen in the past, my continuations of mods aren't just modifying some things, they are pretty invasive and basically change everything internally.

It wasn't this way at first, I wanted to PR some stuff to [Hesperus] but after doing parts of it, it became clear that it had grown bigger than a PR.
So then I decided to do Alfheim, as of now it focuses on optimizations, bug fixes and compatibility improvements, but I have more plans.

[Hesperus]: https://www.curseforge.com/minecraft/mc-mods/hesperus
[Phosphor]: https://www.curseforge.com/minecraft/mc-mods/phosphor-forge

## Credits

Alfheim, Valkyrie and Red Core are by Luna Mira Lage (Desoroxxx) and [Red Studio](https://github.com/Red-Studio-Ragnarok).
Alfheim builds on [Phosphor] by Angeline (@jellysquid) and [Hesperus] by embeddedt and kappa-maintainer.
The colored lighting is modeled on [Colorful Lighting](https://github.com/erykczy/colorful-lighting) by erykczy and
its Sodium port, [colorful-lighting-sodium](https://github.com/Camawama/colorful-lighting-sodium) by Camawama, written
fresh for 1.12.2.
