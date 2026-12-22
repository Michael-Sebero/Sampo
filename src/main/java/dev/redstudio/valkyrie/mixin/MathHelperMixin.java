package dev.redstudio.valkyrie.mixin;

import net.jafama.FastMath;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MathHelper.class)
public final class MathHelperMixin {

	/// Sampo: Jafama's quick sine and cosine return 1 for NaN and for angles past about 6.59 million, where vanilla's
	/// table gives 0. Vanilla depends on that: until the player is first hurt, `EntityRenderer#hurtCameraEffect` takes
	/// the sine of 0 / 0 whenever a frame falls exactly on a tick, and a sine of 1 there tilts the view by 14 degrees.
	/// Such single tilted frames made the screen seem to shake. The comparison is false for NaN.
	@Unique
	private static boolean sampo$inQuickRange(final float angle) {
		return Math.abs(angle) < 6_500_000;
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static float sin(float value) {
		return sampo$inQuickRange(value) ? (float) FastMath.sinQuick(value) : 0;
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static float cos(float value) {
		return sampo$inQuickRange(value) ? (float) FastMath.cosQuick(value) : 0;
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static float sqrt(float value) {
		return (float) FastMath.sqrtQuick(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static float sqrt(double value) {
		return (float) FastMath.sqrt(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int floor(float value) {
		return (int) FastMath.floor(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int fastFloor(double value) {
		return (int) FastMath.floor(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int floor(double value) {
		return (int) FastMath.floor(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int absFloor(double value) {
		return (int) FastMath.floor(Math.abs(value));
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int abs(int value) {
		return FastMath.abs(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int ceil(float value) {
		return (int) FastMath.ceil(value);
	}

	/// @reason Improving performance
	/// @author Luna Mira Lage (Desoroxxx)
	@Overwrite
	public static int ceil(double value) {
		return (int) FastMath.ceil(value);
	}
}
