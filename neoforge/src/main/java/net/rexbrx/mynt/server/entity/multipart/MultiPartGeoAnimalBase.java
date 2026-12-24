package net.rexbrx.mynt.server.entity.multipart;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.rexbrx.mynt.morehitboxes.api.EntityHitboxData;
import net.rexbrx.mynt.morehitboxes.api.EntityHitboxDataFactory;
import net.rexbrx.mynt.morehitboxes.api.GeckoLibMultiPartEntity;
import net.rexbrx.mynt.morehitboxes.api.MultiPart;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.geckolib.GeoAnimalBase;

/**
 * {@link GeoAnimalBase} com multi-hitbox ligado ao GeckoLib: no JSON de hitboxes,
 * {@code "ref": "<osso>"} faz a hitbox seguir um osso/animacao do modelo.
 *
 * <pre>{@code
 * public class Bear extends MultiPartGeoAnimalBase<Bear> {
 *     public Bear(EntityType<? extends Bear> type, Level level) { super(type, level); }
 *     @Override public AnimalSpec getSpec() { return SPEC; }
 * }
 * }</pre>
 */
public abstract class MultiPartGeoAnimalBase<T extends MultiPartGeoAnimalBase<T>> extends GeoAnimalBase
        implements GeckoLibMultiPartEntity<T> {

    private final EntityHitboxData<T> hitboxData = EntityHitboxDataFactory.create(self());

    protected MultiPartGeoAnimalBase(EntityType<? extends AnimalBase> type, Level level) {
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
