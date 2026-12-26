package io.github.piscescup.fabricmc.api.poi;

import io.github.piscescup.fabricmc.api.RegisterFactory;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public final class POIRegisterFactory
    extends RegisterFactory<PoiType>
{
    private POIRegisterFactory(String namespace) {
        super(Registries.POINT_OF_INTEREST_TYPE, namespace);
    }

    @Contract("_ -> new")
    @NotNull
    public static POIRegisterFactory ofNamespace(@NotNull String namespace) {
        return new POIRegisterFactory(namespace);
    }

    @Contract("_ -> new")
    public POIPreRegistrable.@NotNull MatchingStates path(@NotNull String path) {
        return new POIRegister(context, id(path));
    }
}
