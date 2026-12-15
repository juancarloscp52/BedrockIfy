package me.juancarloscp52.bedrockify.mixin.common.features.recipes;

import me.juancarloscp52.bedrockify.Bedrockify;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    /**
     * Hides either the Bedrock recipes, or the vanilla recipes that they replace, from the recipe registry.
     */
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeMap;create(Lnet/minecraft/core/HolderLookup;)Lnet/minecraft/world/item/crafting/RecipeMap;"), index = 0)
    private static HolderLookup<Recipe<?>> prepareRecipes(HolderLookup<Recipe<?>> original) {
        if (!(original instanceof HolderLookup.RegistryLookup<Recipe<?>> registry)) {
            return original;
        }

        final boolean bBERecipeEnabled = Bedrockify.getInstance().settings.isBedrockRecipesEnabled();

        // Recipe paths which namespace equals ${Bedrockify.MOD_ID}
        final Set<String> bedrockifyRecipeIds = registry.listElements()
                .map(recipe -> recipe.key().identifier())
                .filter(id -> id.getNamespace().equals(Bedrockify.MOD_ID))
                .map(Identifier::getPath)
                .collect(Collectors.toSet());

        return new HolderLookup.RegistryLookup.Delegate<>() {
            @Override
            public HolderLookup.RegistryLookup<Recipe<?>> parent() {
                return registry;
            }

            @Override
            public Stream<Holder.Reference<Recipe<?>>> listElements() {
                return registry.listElements().filter(recipe -> {
                    final Identifier id = recipe.key().identifier();
                    if (bBERecipeEnabled) {
                        // Drop the vanilla recipe when bedrockify provides one with the same path.
                        return !(id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && bedrockifyRecipeIds.contains(id.getPath()));
                    }
                    return !id.getNamespace().equals(Bedrockify.MOD_ID);
                });
            }
        };
    }
}
