package net.rexbrx.mynt.ik;

import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

@FunctionalInterface
public interface IkTarget<T extends Entity> {
    /**
     * @param effector posição atual do efetor, no espaço de render do modelo (pixels)
     * @param dest     onde escrever o alvo, no mesmo espaço
     * @return false para pular o frame (o membro fica como animado)
     */
    boolean compute(T entity, float partialTick, Vector3f effector, Vector3f dest);
}
