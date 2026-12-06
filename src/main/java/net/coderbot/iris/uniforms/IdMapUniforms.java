package net.coderbot.iris.uniforms;

import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import com.gtnewhorizons.angelica.compat.mojang.InteractionHand;
import com.gtnewhorizons.angelica.dynamiclights.DynamicLightEquipment;
import net.coderbot.iris.gl.uniform.DynamicUniformHolder;
import net.coderbot.iris.gl.uniform.UniformHolder;
import net.coderbot.iris.gl.uniform.UniformUpdateFrequency;
import net.coderbot.iris.shaderpack.IdMap;
import net.coderbot.iris.shaderpack.materialmap.NamespacedId;
import net.irisshaders.iris.api.v0.item.IrisItemLightProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import static net.coderbot.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME;
import static org.joml.Math.clamp;

public final class IdMapUniforms {

	private IdMapUniforms() {
	}

	public static void addIdMapUniforms(FrameUpdateNotifier notifier, UniformHolder uniforms, IdMap idMap, boolean isOldHandLight) {
		HeldItemSupplier mainHandSupplier = new HeldItemSupplier(InteractionHand.MAIN_HAND, idMap.getItemIdMap(), isOldHandLight);
		HeldItemSupplier offHandSupplier = new HeldItemSupplier(InteractionHand.OFF_HAND, idMap.getItemIdMap(), false);
		notifier.addListener(mainHandSupplier::update);
		notifier.addListener(offHandSupplier::update);

		uniforms
			.uniform1i(UniformUpdateFrequency.PER_FRAME, "heldItemId", mainHandSupplier::getIntID)
			.uniform1i(UniformUpdateFrequency.PER_FRAME, "heldItemId2", offHandSupplier::getIntID)
			.uniform1i(PER_FRAME, "heldBlockLightValue", mainHandSupplier::getLightValue)
			.uniform1i(PER_FRAME, "heldBlockLightValue2", offHandSupplier::getLightValue)
			.uniform3f(PER_FRAME, "heldBlockLightColor", mainHandSupplier::getLightColor)
			.uniform3f(PER_FRAME, "heldBlockLightColor2", offHandSupplier::getLightColor);
	}

    public static void addEntityIdMapUniforms(DynamicUniformHolder uniforms) {
        uniforms.uniform1i("entityId", CapturedRenderingState.INSTANCE::getCurrentRenderedEntity,
            CapturedRenderingState.INSTANCE.getEntityIdNotifier());

        uniforms.uniform1i("blockEntityId", CapturedRenderingState.INSTANCE::getCurrentRenderedBlockEntity,
            CapturedRenderingState.INSTANCE.getBlockEntityIdNotifier());

        uniforms.uniform1i("currentRenderedItemId", CapturedRenderingState.INSTANCE::getCurrentRenderedItem,
            CapturedRenderingState.INSTANCE.getItemIdNotifier());
    }

	/**
	 * Provides the currently held item, and it's light value, in the given hand as a uniform. Uses the item.properties ID map to map the item
	 * to an integer, and the old hand light value to map offhand to main hand.
	 */
	private static class HeldItemSupplier {
		private final InteractionHand hand;
		private final Object2IntFunction<NamespacedId> itemIdMap;
		private final boolean applyOldHandLight;
		private final Vector3f lightColor = new Vector3f(IrisItemLightProvider.DEFAULT_LIGHT_COLOR);
		private int intID;
		private int lightValue;

		HeldItemSupplier(InteractionHand hand, Object2IntFunction<NamespacedId> itemIdMap, boolean shouldApplyOldHandLight) {
			this.hand = hand;
			this.itemIdMap = itemIdMap;
			this.applyOldHandLight = shouldApplyOldHandLight && hand == InteractionHand.MAIN_HAND;
		}

		private void invalidate() {
			intID = -1;
			lightValue = 0;
			lightColor.set(IrisItemLightProvider.DEFAULT_LIGHT_COLOR);
		}

		/**
		 * Damn you chisel beacon
		 */
		private static int clampEmission(int emission) {
			return clamp(0, 15, emission);
		}

		public void update() {
			EntityPlayer player = Minecraft.getMinecraft().thePlayer;

			if (player == null) {
				// Not valid when the player doesn't exist
				invalidate();
				return;
			}

			ItemStack heldStack = hand.getItemInHand(player);
			ItemStack fallbackStack = null;
			if (hand == InteractionHand.OFF_HAND && getEmission(player, heldStack) == 0
				&& getEmission(player, InteractionHand.MAIN_HAND.getItemInHand(player)) == 0) {
				fallbackStack = findInventoryLight(player);
			}

			if (fallbackStack != null) {
				heldStack = fallbackStack;
			}

			if (heldStack == null || heldStack.getItem() == null) {
				invalidate();
				return;
			}

			Item heldItem = heldStack.getItem();
			ResourceLocation heldItemId = new ResourceLocation(Item.itemRegistry.getNameForObject(heldItem));
			intID = itemIdMap.applyAsInt(new NamespacedId(heldItemId.getResourceDomain(), heldItemId.getResourcePath()));
			lightValue = getEmission(player, heldStack);
			setLightColor(player, heldStack);

			if (applyOldHandLight) {
				ItemStack offHandStack = InteractionHand.OFF_HAND.getItemInHand(player);
				int offHandEmission = getEmission(player, offHandStack);
				if (offHandEmission > lightValue) {
					lightValue = offHandEmission;
					setLightColor(player, offHandStack);
				}
			}
		}

		private void setLightColor(EntityPlayer player, ItemStack stack) {
			lightColor.set(IrisItemLightProvider.DEFAULT_LIGHT_COLOR);
			if (stack != null && stack.getItem() != null) {
				Vector3f itemColor = ((IrisItemLightProvider) stack.getItem()).getLightColor(player, stack);
				if (itemColor != null) {
					lightColor.set(itemColor);
				}
			}
		}

		private static int getEmission(EntityPlayer player, ItemStack stack) {
			if (stack == null || stack.getItem() == null) {
				return 0;
			}

			return clampEmission(((IrisItemLightProvider) stack.getItem()).getLightEmission(player, stack));
		}

		private static ItemStack findInventoryLight(EntityPlayer player) {
			final ItemStack[] brightestStack = {null};
			final int[] brightestEmission = {0};

			for (ItemStack stack : player.inventory.armorInventory) {
				int emission = getEmission(player, stack);
				if (emission > brightestEmission[0]) {
					brightestEmission[0] = emission;
					brightestStack[0] = stack;
				}
			}

			DynamicLightEquipment.forEachItem(player, stack -> {
				int emission = getEmission(player, stack);
				if (emission > brightestEmission[0]) {
					brightestEmission[0] = emission;
					brightestStack[0] = stack;
				}
			});

			return brightestStack[0];
		}

		public int getIntID() {
			return intID;
		}

		public int getLightValue() {
			return lightValue;
		}

		public Vector3fc getLightColor() {
			return lightColor;
		}
	}
}
