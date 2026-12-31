package com.maverick.puddle.widget

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.maverick.puddle.R

data class PetLayouts(
    @param:LayoutRes val idle: Int,
    @param:LayoutRes val sleeping: Int,
    @param:LayoutRes val bounce: Int,
    @param:LayoutRes val wobble: Int,
    @param:LayoutRes val spin: Int,
    @param:LayoutRes val treat: Int,
    @param:LayoutRes val grumpy: Int,
)

// Once a pet is released, never rename or remove its provider or change its storage prefix:
// placed widgets are tied to the provider's class name, and the prefix finds the pet's memory.
enum class Pet(
    @param:StringRes val displayName: Int,
    @param:DrawableRes val portrait: Int,
    val provider: Class<out PetWidgetProvider>,
    val storagePrefix: String,
    val layouts: PetLayouts,
) {
    Puddle(
        displayName = R.string.pet_puddle,
        portrait = R.drawable.pet_idle_0,
        provider = PuddleWidgetProvider::class.java,
        storagePrefix = "",
        layouts = PetLayouts(
            idle = R.layout.pet_idle,
            sleeping = R.layout.pet_sleeping,
            bounce = R.layout.pet_reaction_bounce,
            wobble = R.layout.pet_reaction_wobble,
            spin = R.layout.pet_reaction_spin,
            treat = R.layout.pet_reaction_treat,
            grumpy = R.layout.pet_reaction_grumpy,
        ),
    ),
    Mint(
        displayName = R.string.pet_mint,
        portrait = R.drawable.pet_mint_idle_0,
        provider = MintWidgetProvider::class.java,
        storagePrefix = "mint_",
        layouts = PetLayouts(
            idle = R.layout.pet_mint_idle,
            sleeping = R.layout.pet_mint_sleeping,
            bounce = R.layout.pet_mint_reaction_bounce,
            wobble = R.layout.pet_mint_reaction_wobble,
            spin = R.layout.pet_mint_reaction_spin,
            treat = R.layout.pet_mint_reaction_treat,
            grumpy = R.layout.pet_mint_reaction_grumpy,
        ),
    ),
    Lava(
        displayName = R.string.pet_lava,
        portrait = R.drawable.pet_lava_idle_0,
        provider = LavaWidgetProvider::class.java,
        storagePrefix = "lava_",
        layouts = PetLayouts(
            idle = R.layout.pet_lava_idle,
            sleeping = R.layout.pet_lava_sleeping,
            bounce = R.layout.pet_lava_reaction_bounce,
            wobble = R.layout.pet_lava_reaction_wobble,
            spin = R.layout.pet_lava_reaction_spin,
            treat = R.layout.pet_lava_reaction_treat,
            grumpy = R.layout.pet_lava_reaction_grumpy,
        ),
    ),
    Biscuit(
        displayName = R.string.pet_biscuit,
        portrait = R.drawable.pet_biscuit_idle_0,
        provider = BiscuitWidgetProvider::class.java,
        storagePrefix = "biscuit_",
        layouts = PetLayouts(
            idle = R.layout.pet_biscuit_idle,
            sleeping = R.layout.pet_biscuit_sleeping,
            bounce = R.layout.pet_biscuit_reaction_bounce,
            wobble = R.layout.pet_biscuit_reaction_wobble,
            spin = R.layout.pet_biscuit_reaction_spin,
            treat = R.layout.pet_biscuit_reaction_treat,
            grumpy = R.layout.pet_biscuit_reaction_grumpy,
        ),
    );

    companion object {
        fun named(name: String?): Pet? = entries.find { it.name == name }
    }
}
