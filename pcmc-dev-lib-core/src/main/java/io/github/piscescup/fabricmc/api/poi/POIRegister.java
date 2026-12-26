package io.github.piscescup.fabricmc.api.poi;

import io.github.piscescup.fabricmc.api.Register;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.pcommon.lang.validation.ArgumentValidation;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import io.github.piscescup.pcommon.lang.validation.StateValidation;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
final class POIRegister
    extends Register<PoiType, PoiType, POIPostRegistrable>
    implements POIPreRegistrable, POIPostRegistrable,
                POIPreRegistrable.MatchingStates, POIPreRegistrable.MaxTickets,
                POIPreRegistrable.ValidRange
{
    private Set<BlockState> matchingStates;
    private int maxTickets;
    private int validRange;

    POIRegister(RegistrationContext context, Identifier id) {
        super(BuiltInRegistries.POINT_OF_INTEREST_TYPE, id, context);
    }

    /**
     * Derives the translation key used for localized display text.
     *
     * <p>Implementations may obtain the key from the registered value, so this
     * method is used after registration has completed successfully.</p>
     *
     * @return the non-null, non-blank translation key
     */
    @Override
    protected String translateKey() {
        return id.toLanguageKey("poi");
    }

    @Override
    public MaxTickets matchingStates(@NotNull Set<BlockState> matchingStates) {
        NullValidation.requireNonNull(matchingStates, "matchingStates");
        StateValidation.checkState(
            !matchingStates.isEmpty(), "matchingStates must not be empty."
        );

        this.matchingStates = matchingStates;
        return this;
    }

    @Override
    public ValidRange maxTickets(int maxTickets) {
        ArgumentValidation.requiresNonNegative(maxTickets);

        this.maxTickets = maxTickets;
        return this;
    }

    @Override
    public POIPreRegistrable validRange(int validRange) {
        ArgumentValidation.requiresNonNegative(validRange);
        this.validRange = validRange;
        return this;
    }

    @Override
    protected PoiType registerEntry() {
        return PoiHelper.register(id, maxTickets, validRange, matchingStates);
    }

    @Override
    protected POIPostRegistrable self() {
        return this;
    }
}
