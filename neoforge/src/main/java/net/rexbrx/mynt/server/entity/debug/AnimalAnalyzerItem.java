package net.rexbrx.mynt.server.entity.debug;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * "Animal Analyzer" ({@code animallib:analyzer}). Clique direito em um animal da AnimalLib: imprime tudo no chat,
 * no console e em arquivo. A logica fica em {@link AnimalAnalyzerEvents} (evento de interacao), nao aqui.
 * Agachado + clique: chat so com o resumo.
 */
public class AnimalAnalyzerItem extends Item {
    public AnimalAnalyzerItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
