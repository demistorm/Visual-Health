# Visual Health 🩸
Clientside mod adding visible damage to hurt mobs and players!

Damage works in **tiers**, not based on hits. The tiers are based on how much health the mob has. The idea is that 
at a glance a player can have a rough idea of how much health is left. A heavily damaged creeper will only need 1 
more hit whereas a lightly hurt baby zombie is going to take a much greater beating.


<details>
<summary>Default Tier Summary</summary>

| Tier | Health % | Condition |
|------|-------------------|-----------|
| 0 | 100% | Full health (no wounds) |
| 1 | 99% - 80% | Minor damage |
| 2 | 79% - 60% | Light damage |
| 3 | 59% - 40% | Moderate damage |
| 4 | 39% - 20% | Heavy damage |
| 5 | 19% - 0% | Critical damage |


</details>


---

## Features
### Per-Weapon Damage
Different weapons apply different damage textures depending on what was used to knock the entity's health down a tier. There are individual textures for sword, axe, trident, and spear damage. There is also a generic damage texture used for punches, fire, falls, etc.
### Entity-Specific Damage
Many mobs have specific colored damage to aid immersion. For instance, spider damage is a light blue to match real life, creeper damage is a dark green to match the grassiness, etc.
### Emissives
On Endermen, damage will glow like their eyes in the dark! (shaders supported)

(2.0.0+) Similarly, the Enderdragon will have glowing damage as it gets lower in health!
### Resource Pack Support
This mod should be compatible with **most** resource packs. Tested extensively with Fresh Animations and its extensions. Also compatible with EMF model variants (like the creepers found in FA: Creepers).
*This improved drastically with the 2.0.0 update, so if something didn't work before, it might work now!*
### Mod Support
Should work with modded mobs, as long as they use standard Minecraft rendering methods.
*This was also significantly improved in 2.0.0+ :)*

## Configuration
- How *much* damage will be shown ranging from a multiplier of 10 to 100%. At 100% a low-health mob will be almost entirely covered in wounds.
- How *many* damage tiers to use (defaults to 5, ranges from 2 to 10). Density will be the same at a given health level and equivalent tier
- Configurable damage colors (red, black, white, only affects mobs without specific damage colors)
- Passive mob damage (defaults to true, whether to show damage on passive mobs or not, things like cows, pigs, polar bears, etc)
- Villager damage (defaults to false, only can be enabled if passive mob damage is true)
- Custom player and entity-specific damage color overrides! Input any hex color with the CUSTOM setting in the 
config screen (also has EMISSVE and DISABLED options). *(2.1.0+) Entity Overrides support entity types, tags, names, and UUIDs of specific players/entities along with the use of \*wildcards!* 
- And more! (check out the "Extras" and "Additional Options" screens in the config menu!)

*Mod Menu is required on Fabric to change settings in-game.*

---

## Compat
Visual Health does a lot of work to swap textures from mobs before the render that you see. If you have any issues with the mods listed here or with another one, feel free to create a Github issue or reach out on Discord (no promises of a fix but I generally try).

VH includes specific compatability for: **Iris, ImmediatelyFast, Physics Mod (by Haubna), Corpse, and Sable Ragdolls** with planned compat for additional mods coming in later updates.

In the future, I will also add an API allowing other mods to register their own damage types and textures. More on that when it is added :)

---

## Contact
For any questions/issues/ideas, feel free to contact me on [Discord](https://discord.gg/7uttzPbTGq) or [Matrix](https://matrix.to/#/#stormcommunity:matrix.org) :)

I also just wanted to give a quick thanks to all that have supported me on Ko-fi and the awesome members testing new updates and giving feedback in [Discord](https://discord.gg/7uttzPbTGq)!