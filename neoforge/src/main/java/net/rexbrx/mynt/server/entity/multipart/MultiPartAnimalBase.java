package net.rexbrx.mynt.server.entity.multipart;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.rexbrx.mynt.morehitboxes.api.EntityHitboxData;
import net.rexbrx.mynt.morehitboxes.api.EntityHitboxDataFactory;
import net.rexbrx.mynt.morehitboxes.api.MultiPart;
import net.rexbrx.mynt.morehitboxes.api.MultiPartEntity;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * {@link AnimalBase} com multi-hitbox (More Hitboxes, sem GeckoLib). As hitboxes vem do JSON
 * {@code data/<modid>/hitboxes/<entidade>.json}.
 *
 * <pre>{@code
 * public class Deer extends MultiPartAnimalBase<Deer> {
 *     public Deer(EntityType<? extends Deer> type, Level level) { super(type, level); }
 *     @Override public AnimalSpec getSpec() { return SPEC; }
 * }
 * }</pre>
 * As partes recalculam o tamanho sozinhas quando o animal cresce ou vira carcaca
 * (via {@code AnimalBase#onDimensionsChanged}); dano em uma parte vai para a entidade principal.
 */
public abstract class MultiPartAnimalBase<T extends MultiPartAnimalBase<T>> extends AnimalBase
        implements MultiPartEntity<T> {

    private final EntityHitboxData<T> hitboxData = EntityHitboxDataFactory.create(self());

    protected MultiPartAnimalBase(EntityType<? extends AnimalBase> type, Level level) {
        super(type, level);
    }

    @SuppressWarnings("unchecked")
    public final T self() {
        return (T) this;
    }

    @Override
    public EntityHitboxData<T> getEntityHitboxData() {
        return hitboxData;
    }

    @Override
    public boolean partHurt(MultiPart<T> part, DamageSource source, float amount) {
        return hurt(source, amount);
    }
}
