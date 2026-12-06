package com.gtnewhorizons.angelica.dynamiclights;

import baubles.common.lib.PlayerHandler;
import com.gtnewhorizons.angelica.compat.ModStatus;
import cpw.mods.fml.common.Loader;
import lain.mods.cos.CosmeticArmorReworked;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class DynamicLightEquipment {
    private static final CopyOnWriteArrayList<EquipmentProvider> PROVIDERS = new CopyOnWriteArrayList<>();
    private static volatile TinkersAccessors tinkersAccessors;
    private static final ClassValue<Field[]> EQUIPMENT_FIELDS = new ClassValue<>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            final List<Field> fields = new ArrayList<>();
            for (Field field : type.getDeclaredFields()) {
                if (!isInventoryField(field.getName())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    fields.add(field);
                } catch (RuntimeException ignored) {
                    // Ignore inaccessible or version-specific compatibility fields.
                }
            }
            return fields.toArray(new Field[0]);
        }
    };

    static {
        registerProvider(DynamicLightEquipment::collectBaubles);
        registerProvider(DynamicLightEquipment::collectCosmeticArmor);
        registerProvider(DynamicLightEquipment::collectTinkersConstruct);
    }

    private DynamicLightEquipment() {
    }

    public static void registerProvider(EquipmentProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("provider must not be null");
        }
        PROVIDERS.addIfAbsent(provider);
    }

    public static void forEachItem(EntityPlayer player, Consumer<ItemStack> consumer) {
        if (player == null || consumer == null) {
            return;
        }
        for (EquipmentProvider provider : PROVIDERS) {
            provider.forEachItem(player, consumer);
        }
    }

    private static void collectBaubles(EntityPlayer player, Consumer<ItemStack> consumer) {
        if (!ModStatus.isBaublesLoaded) {
            return;
        }
        final IInventory inventory = PlayerHandler.getPlayerBaubles(player);
        collectInventory(inventory, consumer);
    }

    private static void collectCosmeticArmor(EntityPlayer player, Consumer<ItemStack> consumer) {
        if (!ModStatus.isCosmeticArmorReworkedLoaded) {
            return;
        }
        collectInventory(CosmeticArmorReworked.invMan.getCosArmorInventoryClient(player.getUniqueID()), consumer);
    }

    private static void collectTinkersConstruct(EntityPlayer player, Consumer<ItemStack> consumer) {
        if (!Loader.isModLoaded("TConstruct")) {
            return;
        }

        final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        collectTinkersObject(player.getExtendedProperties("TConstruct"), consumer, visited, 0);
        collectTinkersObject(player.getExtendedProperties("TPlayerStats"), consumer, visited, 0);

        final TinkersAccessors accessors = getTinkersAccessors(player);
        for (Method method : accessors.playerMethods) {
            try {
                collectTinkersObject(method.invoke(null, player), consumer, visited, 0);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // Tinkers' Construct is optional; missing client compatibility classes are expected.
            }
        }
        for (Field field : accessors.staticFields) {
            try {
                collectTinkersObject(field.get(null), consumer, visited, 0);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // Tinkers' Construct is optional; missing client compatibility fields are expected.
            }
        }
    }

    private static TinkersAccessors getTinkersAccessors(EntityPlayer player) {
        TinkersAccessors cached = tinkersAccessors;
        if (cached != null) {
            return cached;
        }

        synchronized (DynamicLightEquipment.class) {
            cached = tinkersAccessors;
            if (cached != null) {
                return cached;
            }

            final List<Method> playerMethods = new ArrayList<>();
            final List<Field> staticFields = new ArrayList<>();
            for (String className : new String[] {
                "tconstruct.armor.player.TPlayerStats",
                "tconstruct.armor.player.ArmorProxyClient",
                "tconstruct.armor.ArmorProxyClient"
            }) {
                try {
                    final Class<?> type = Class.forName(className, false, player.getClass().getClassLoader());
                    for (Method method : type.getDeclaredMethods()) {
                        final String name = method.getName().toLowerCase(Locale.ROOT);
                        if (method.getParameterCount() == 1 && method.getParameterTypes()[0].isInstance(player)
                            && Modifier.isStatic(method.getModifiers())
                            && ((name.startsWith("get") && name.contains("stat"))
                            || (name.equals("get") && type.isAssignableFrom(method.getReturnType())))) {
                            method.setAccessible(true);
                            playerMethods.add(method);
                        }
                    }
                    for (Field field : type.getDeclaredFields()) {
                        if (Modifier.isStatic(field.getModifiers()) && isInventoryField(field.getName())) {
                            field.setAccessible(true);
                            staticFields.add(field);
                        }
                    }
                } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                    // Tinkers' Construct is optional; missing client compatibility classes are expected.
                }
            }
            cached = new TinkersAccessors(playerMethods.toArray(new Method[0]), staticFields.toArray(new Field[0]));
            tinkersAccessors = cached;
            return cached;
        }
    }

    private static void collectTinkersObject(Object object, Consumer<ItemStack> consumer, Set<Object> visited, int depth) {
        if (object == null || depth > 3 || !visited.add(object)) {
            return;
        }
        if (object instanceof IInventory inventory) {
            collectInventory(inventory, consumer);
            return;
        }

        for (Field field : EQUIPMENT_FIELDS.get(object.getClass())) {
            try {
                collectTinkersObject(field.get(object), consumer, visited, depth + 1);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // Ignore inaccessible or version-specific compatibility fields.
            }
        }
    }

    private static boolean isInventoryField(String name) {
        final String normalized = name.toLowerCase();
        return normalized.contains("inventory") || normalized.contains("armor") || normalized.contains("extended");
    }

    private static void collectInventory(IInventory inventory, Consumer<ItemStack> consumer) {
        if (inventory == null) {
            return;
        }
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            final ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null) {
                consumer.accept(stack);
            }
        }
    }

    @FunctionalInterface
    public interface EquipmentProvider {
        void forEachItem(EntityPlayer player, Consumer<ItemStack> consumer);
    }

    private static final class TinkersAccessors {
        private final Method[] playerMethods;
        private final Field[] staticFields;

        private TinkersAccessors(Method[] playerMethods, Field[] staticFields) {
            this.playerMethods = playerMethods;
            this.staticFields = staticFields;
        }
    }
}