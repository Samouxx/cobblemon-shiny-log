# Cobblemon Shiny Dex

A Shiny Dex for [Cobblemon](https://modrinth.com/mod/cobblemon) 1.8 on Minecraft 1.21.1, for Fabric and NeoForge.

![The Shiny Dex](images/shiny-dex.jpg)

Every shiny Pokémon you get is logged: caught, hatched, traded or given. Press **J** to open your Shiny Dex. The key can be changed in Controls. Look at another player and press **J** to open theirs.

The Shiny Dex shows:
- how many shinies you have, and how many species;
- each shiny in animated 3D, newest first, with its Poké Ball and the date;
- the full name, ball and time when you hover over one.

Shinies you already owned when you installed the mod (in your party or PC) are added the first time, without a date.

## Requirements

- Minecraft 1.21.1, Cobblemon 1.8 or newer.
- Fabric: Fabric API. NeoForge: nothing more than what Cobblemon needs.
- Install it on both the server and the clients. Players with the mod can still join servers without it.

The log is saved in the world folder, in `cobblemon_shiny_dex/<player UUID>.json`.

## License

MIT
