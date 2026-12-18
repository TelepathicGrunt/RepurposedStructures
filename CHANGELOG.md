### **(V.7.9.2 Changes) (26.4 Minecraft)**

#### Misc:
Fixed crash in Nether and End due to terrain checks null errors


### **(V.7.9.1 Changes) (26.4 Minecraft) (Config Datapack Updated)**

#### Monuments:
Icy Monuments outside pattern's blocks changed to look nicer

##### Misc:
Updated RS NBT files so DataFixerUpper does not need to run for them at runtime.


### **(V.7.9.0 Changes) (26.4 Minecraft) (Config Datapack Updated)**

##### Misc:
Updated to 26.4 MC. 

#### Pyramids:
Snowy and Icy Pyramids updated to have new blocks

Icy Pyramid has a new trap design

#### Mansions:
Snowy Mansions updated to have new blocks

All RS Mansions loot tables adjusted to have music discs whose color matches the mansion's biome better

Adjusted outside pieces slightly for all RS mansions

Fixed issue where Mansion blocks could get waterlogged

#### Mineshafts:
Icy Mineshafts updated to have new blocks

Fixed Icy Mineshafts able to have too many or too little spawners

Icy Mineshaft spawners can have Frostbite mob

Icy Mineshaft loot tables adjusted

#### Monuments:
Icy Monuments updated to have new blocks

Icy Monuments can spawn Frostbite mob over time

#### Dungeons:
Snowy and Icy Dungeons updated to have new blocks

Snowy and Icy Dungeons spawners can have Frostbite mob

Snowy and Icy Dungeons loot tables adjusted

Icy Dungeons can spawn in Ice Caves now regardless of surface biome above

#### Outposts:
Snowy and Icy Outposts updated to have new blocks

Snowy and Icy Outposts loot tables adjusted

#### Ruins:
Icy Land Ruins blocks slightly adjusted

#### Igloos:
All RS Igloo loot table has a chance of a specific music disc

#### Note:
RS Structure NBTs are not ran through DataFixerUpper ahead of time so the NBTs will be updated by MC at runtime.
Extremely tiny impact to performance when loading a structure piece to memory for first time.
Will try and fix my datagen soon(tm) so pieces are updated in the mod jar and won't need runtime DataFixerUpper.