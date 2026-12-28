package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenameRules;
import com.christian.vaulttweaks.rename.TermRenamer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Optional client-side JEI 10.2.1.1009 integration (gated by {@link VaultTweaksMixinPlugin} on mod id "jei").
 *
 * <p>JEI's {@code ElementPrefixParser.NO_PREFIX} supplies the strings indexed for every ingredient's
 * display name (used by both {@code ElementSearch} and {@code ElementSearchLowMem}). Returning both
 * the original lowercase display name and the renamed alias lets players search by either term
 * (including partial words) regardless of the rename toggle, without changing JEI display or sorting,
 * without duplicating search results ({@code ElementSearch} deduplicates in an {@code IdentityHashMap}
 * set; {@code ElementSearchLowMem} short-circuits per element), and without breaking
 * {@code IngredientFilter#searchForMatchingElement} (which looks up by the original display name).
 */
@Mixin(targets = "mezz.jei.common.search.ElementPrefixParser", remap = false)
public abstract class JeiElementPrefixParserMixin {
    @Redirect(
            method = "lambda$static$1(Lmezz/jei/common/ingredients/IListElementInfo;)Ljava/util/Collection;",
            at = @At(value = "INVOKE", target = "Ljava/util/List;of(Ljava/lang/Object;)Ljava/util/List;"),
            require = 0,
            remap = false
    )
    private static List<String> vaulttweaks$addRenamedDisplayNameAlias(Object originalNameObj) {
        if (originalNameObj instanceof String originalName) {
            String renamed = TermRenameRules.rewrite(originalName, TermRenamer.englishClient());
            if (!renamed.equals(originalName)) {
                return List.of(originalName, renamed);
            }
            return List.of(originalName);
        }
        return List.of(String.valueOf(originalNameObj));
    }
}
