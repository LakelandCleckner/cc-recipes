package io.github.lakelandcleckner.ccrecipes;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.common.Mod;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Adds a "recipes" Lua API to every ComputerCraft computer: the server's real crafting-table recipes
 * (datapacks and KubeJS changes included), for the inv app's turtle crafter.
 *   recipes.get("minecraft:piston") -> { {id=, shaped=, w=, h=, count=, slots={ [1..9] = {"item:id", ...} }}, ... }
 *   recipes.has("minecraft:piston") -> boolean
 *   recipes.list() -> { {name=, displayName=, maxStackSize=}, ... } (every craftable item)
 */
@Mod(CcRecipes.MODID)
public class CcRecipes {
    public static final String MODID = "cc_recipes";
    private static final int MAX_OPTIONS = 32;

    private static RecipeManager indexedFor;
    private static Map<String, List<Map<String, Object>>> index = new HashMap<>();
    private static Map<Integer, Object> names = new HashMap<>();

    public CcRecipes() {
        ComputerCraftAPI.registerAPIFactory(sys -> new Api());
    }

    private static synchronized Map<String, List<Map<String, Object>>> index() throws LuaException {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new LuaException("Server not running");
        RecipeManager rm = server.getRecipeManager();
        if (rm == indexedFor) return index;
        HolderLookup.Provider reg = server.registryAccess();
        Map<String, List<Map<String, Object>>> out = new HashMap<>();
        Map<Integer, Object> nl = new HashMap<>();
        for (RecipeHolder<CraftingRecipe> h : rm.getAllRecipesFor(RecipeType.CRAFTING)) {
            try {
                CraftingRecipe r = h.value();
                if (r.isSpecial()) continue;
                ItemStack res = r.getResultItem(reg);
                if (res == null || res.isEmpty()) continue;
                NonNullList<Ingredient> ings = r.getIngredients();
                if (ings.isEmpty()) continue;
                int w = 3, hgt = 3;
                boolean shaped = r instanceof ShapedRecipe;
                if (shaped) { w = ((ShapedRecipe) r).getWidth(); hgt = ((ShapedRecipe) r).getHeight(); }
                else if (ings.size() > 9) continue;
                if (w > 3 || hgt > 3) continue;
                Map<Integer, Object> slots = new HashMap<>();
                boolean bad = false;
                for (int i = 0; i < ings.size(); i++) {
                    Ingredient ing = ings.get(i);
                    if (ing == null || ing.isEmpty()) continue;
                    int slot = shaped ? (i / w) * 3 + (i % w) + 1 : i + 1;
                    LinkedHashSet<String> ids = new LinkedHashSet<>();
                    for (ItemStack s : ing.getItems()) {
                        if (s.isEmpty()) continue;
                        ids.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
                        if (ids.size() >= MAX_OPTIONS) break;
                    }
                    if (ids.isEmpty()) { bad = true; break; }
                    Map<Integer, Object> opt = new HashMap<>();
                    int n = 1;
                    for (String id : ids) opt.put(n++, id);
                    slots.put(slot, opt);
                }
                if (bad || slots.isEmpty()) continue;
                Map<String, Object> e = new HashMap<>();
                e.put("id", h.id().toString());
                e.put("shaped", shaped);
                e.put("w", w);
                e.put("h", hgt);
                e.put("count", res.getCount());
                e.put("slots", slots);
                String outId = BuiltInRegistries.ITEM.getKey(res.getItem()).toString();
                if (!out.containsKey(outId)) {
                    Map<String, Object> nm = new HashMap<>();
                    nm.put("name", outId);
                    String dn = outId;
                    try { dn = res.getHoverName().getString(); } catch (Throwable ignored2) {}
                    nm.put("displayName", dn);
                    nm.put("maxStackSize", res.getMaxStackSize());
                    nl.put(nl.size() + 1, nm);
                }
                out.computeIfAbsent(outId, k -> new ArrayList<>()).add(e);
            } catch (Throwable ignored) {
            }
        }
        index = out;
        names = nl;
        indexedFor = rm;
        return out;
    }

    public static class Api implements ILuaAPI {
        @Override
        public String[] getNames() { return new String[] { "recipes" }; }

        @LuaFunction
        public final Map<Integer, Object> get(String item) throws LuaException {
            List<Map<String, Object>> l = index().get(item);
            Map<Integer, Object> out = new HashMap<>();
            if (l != null) for (int i = 0; i < l.size(); i++) out.put(i + 1, l.get(i));
            return out;
        }

        @LuaFunction
        public final boolean has(String item) throws LuaException {
            return index().containsKey(item);
        }

        /** every item that has a crafting-table recipe: { {name=, displayName=, maxStackSize=}, ... } */
        @LuaFunction
        public final Map<Integer, Object> list() throws LuaException {
            index();
            return names;
        }

        @LuaFunction
        public final int count() throws LuaException {
            return index().size();
        }
    }
}
