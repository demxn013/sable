package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create;


import net.minecraft.nbt.CompoundTag;

public interface StickerBlockEntityExtension {

    boolean sable$hasConstraint();

    void sable$removeConstraint();

    void sable$tickConstraint();

    CompoundTag sable$saveToContraption();
}
