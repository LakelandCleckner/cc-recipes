# CC Recipes

Adds a `recipes` API to every ComputerCraft computer: the server's real crafting table recipes, with all changes from datapacks and KubeJS. It also comes with `invcrafter`, a program that turns a Crafting Turtle into a crafting helper.

It is a server-side add-on: players don't need to install it.

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1 or newer 21.1.x |
| CC: Tweaked | 1.113 or newer |
| Where | **server only** (also works in single player) |

## The API

| Function | Returns |
|---|---|
| `recipes.get(id)` | a list of recipes that make the item: `{ id=, shaped=, w=, h=, count=, slots = { [1..9] = { "item:id", ... } } }`. Each slot lists the items that fit |
| `recipes.has(id)` | whether the item can be crafted |
| `recipes.list()` | every craftable item: `{ name=, displayName=, maxStackSize= }` |

```lua
for _, r in ipairs(recipes.get("minecraft:piston")) do
  print(r.id, "makes " .. r.count)
  for slot, items in pairs(r.slots) do print(slot, items[1]) end
end
```

Only crafting table recipes are listed. Furnace and machine recipes aren't, nor are special ones such as dyeing armor.

## The crafting turtle

`invcrafter` runs on a Crafting Turtle and crafts what a computer on the same cable puts in its grid. Type `invcrafter startup` on the turtle to run it now and on every boot. It needs no fuel.

The `storage` app in [cc-control-apps](https://github.com/LakelandCleckner/cc-control-apps) uses it to craft anything from your storage system, sub-parts included. Its [crafter guide](https://github.com/LakelandCleckner/cc-control-apps/blob/main/docs/crafter.md) explains the set-up.

## Building

You need Java 21 and an internet connection.

```
./gradlew build
```

On Windows use `gradlew.bat build`. The jar ends up in `build/libs/cc_recipes-1.0.2.jar`.

## Credits

Made by [LakelandCleckner](https://github.com/LakelandCleckner).

This add-on stands on the work of:

- [CC: Tweaked](https://modrinth.com/mod/cc-tweaked) by SquidDev and contributors, based on ComputerCraft by dan200
- [NeoForge](https://neoforged.net) by the NeoForged team

All of them belong to their authors. None of their code or files is included here, and this project is not affiliated with or endorsed by them.

## License

[MIT](LICENSE)
