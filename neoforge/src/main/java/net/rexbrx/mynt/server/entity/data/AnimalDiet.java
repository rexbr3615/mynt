package net.rexbrx.mynt.server.entity.data;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

import net.minecraft.world.item.ItemStack;

import static net.rexbrx.mynt.server.entity.data.FoodCategory.*;

/** Dieta. Mesma semantica do eDietClass antigo (EXPISCIVORE = so peixe; PISCIVORE = carne + peixe). */
public enum AnimalDiet {
    NONE(),
    CARNIVORE(MEAT),
    PISCIVORE(MEAT, FISH),
    EXPISCIVORE(FISH),
    HERBIVORE(PLANT),
    OMNIVORE(MEAT, FISH, PLANT),
    INSECTIVORE(INSECT),
    /** Detritos + comida de carnivoro (carne): detritivoros aproveitam o que sobra dos carnivoros. */
    DETRITIVORE(DETRITUS, MEAT),
    /** Crustaceos + detritos. */
    CRUSTACTIVORE(CRUSTACEAN, DETRITUS),
    PLANKTIVORE(PLANKTON),
    NECTARIVORE(NECTAR);

    private final Set<FoodCategory> categories;

    AnimalDiet(FoodCategory... categories) {
        this.categories = categories.length == 0
                ? EnumSet.noneOf(FoodCategory.class)
                : EnumSet.copyOf(Arrays.asList(categories));
    }

    public boolean eats(FoodCategory category) { return categories.contains(category); }

    public boolean accepts(ItemStack stack) {
        for (FoodCategory c : categories) {
            if (stack.is(c.tag())) return true;
        }
        return false;
    }

    /** Pode comer carcaca fresca (carne) ou em decomposicao (detrito)? */
    public boolean eatsFreshCarcass()  { return eats(MEAT) || eats(DETRITUS); }
    public boolean eatsRottenCarcass() { return eats(DETRITUS); }
}
