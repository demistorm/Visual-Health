## Version 2.1.0
#### Fixes:
- Removed unnecessary startup logs during registration
- Damage now renders on armor as well (1.20.1/1.21.1). If you want to revert this change, add "armor" to the new Texture Filter Overrides menu/config
#### Additions:
- Added a **Texture Filter Overrides** config to the new additional options screen that allows manually specifying certain textures to be excluded/included from damage or not. An example with elytra textures disabled from damage is included in the default config
- Updated icon!
- New **Damage Type Overrides** screen (in Additional Options) which allows customizing what wound type uses what damage texture. Make everything show the axe damage texture if you want!
- Damage opacity can now be configured per-entity in the Entity Overrides menu
- New **Additional Options** screen is available from the Extras screen or the new search button in the top right
#### Other Changes:
- Updated icon with a bit more color/contrast :)
- Moved the project codebase over to [Stonecutter](https://stonecutter.kikugie.dev/) now to make porting/mod updates more straightforward
- Moved the main damage color option into Extras screen

## Version 2.0.5 (1.21.11+)
- Fixes ETF emissive texture compat

## Version 2.0.4
- Default color override hex value in the Overrides config screen is now the hardcoded entity damage 
color instead of the default FF0000
- Fixed certain modded entities and custom EMF models not showing damage (26.2+)
- Fixed rare crash with certain block entities (1.20.1)
- (hopefully) Fixed incompatibility with ETF emissive skins (should properly show fallback now)
- Disabled damage rendering on capes and elytra
- Health values are now rounded when calculating damage tiers (fixes damage showing on players when hearts are full)
- **26.3** support :D

*Apologies for the lack of new feature updates! Larger updates are planned to come in the next few months!*

## Version 2.0.3
- Filtered out TACZ models/textures from taking damage (1.20.1)
- 26.2 support!

## Version 2.0.2
- Adds GL texture fallback for some unreadable AbstractTextures (Ice and Fire's dragons for instance)
- Supports animated mcmeta entity textures (fixes some mobs appearing very strange when hit, like some
from Bosses'Rise and Born in Chaos)

*Let me know on Discord or Matrix if you have any issues!* Thanks for playing with my mod :)

## Version 2.0.1
- Should fix most cases of log spam
- Added back the v1 RenderLayer mode as fallback for unreadable base textures (some textures get modified by 
things like Essential Mod)
- Improved caching and texture stamping for significant performance gains on larger entities
- No longer applies damage to Epic Fight mod's healthbars