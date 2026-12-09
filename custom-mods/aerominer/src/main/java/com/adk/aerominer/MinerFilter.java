package com.adk.aerominer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;
import java.util.regex.Pattern;

/** 过滤条目：物品 / 标签（#）/ 模组（@）。标签与模组支持 * 通配符。 */
public final class MinerFilter {
    public enum Type { ITEM, TAG, MOD }

    public final Type type;
    public final String value;
    private Pattern pattern;

    public MinerFilter(Type type, String value) {
        this.type = type;
        this.value = value;
    }

    /** 解析玩家输入："#c:ores" → 标签，"@create" → 模组，其余 → 物品 id。返回 null 表示无效。 */
    public static MinerFilter parse(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty() || s.length() > 128) return null;
        if (s.startsWith("#")) {
            String v = s.substring(1);
            if (v.isEmpty() || !v.matches("[a-z0-9_.\\-*]+:[a-z0-9_./\\-*]+")) return null;
            return new MinerFilter(Type.TAG, v);
        }
        if (s.startsWith("@")) {
            String v = s.substring(1);
            if (v.isEmpty() || !v.matches("[a-z0-9_.\\-*]+")) return null;
            return new MinerFilter(Type.MOD, v);
        }
        if (!s.contains(":")) s = "minecraft:" + s;
        ResourceLocation id = ResourceLocation.tryParse(s);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id) && !BuiltInRegistries.BLOCK.containsKey(id)) return null;
        return new MinerFilter(Type.ITEM, id.toString());
    }

    public String asText() {
        return switch (type) {
            case ITEM -> value;
            case TAG -> "#" + value;
            case MOD -> "@" + value;
        };
    }

    private Pattern pattern() {
        if (pattern == null) {
            StringBuilder sb = new StringBuilder();
            for (char c : value.toCharArray()) {
                if (c == '*') sb.append(".*");
                else sb.append(Pattern.quote(String.valueOf(c)));
            }
            pattern = Pattern.compile(sb.toString());
        }
        return pattern;
    }

    public boolean matches(BlockState state, ItemStack pick) {
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        switch (type) {
            case ITEM: {
                if (!pick.isEmpty() && BuiltInRegistries.ITEM.getKey(pick.getItem()).toString().equals(value)) return true;
                return blockId.toString().equals(value);
            }
            case MOD: {
                if (value.indexOf('*') < 0) return blockId.getNamespace().equals(value);
                return pattern().matcher(blockId.getNamespace()).matches();
            }
            case TAG: {
                boolean wild = value.indexOf('*') >= 0;
                if (!wild) {
                    ResourceLocation tagId = ResourceLocation.tryParse(value);
                    if (tagId == null) return false;
                    if (!pick.isEmpty() && pick.is(TagKey.create(net.minecraft.core.registries.Registries.ITEM, tagId))) return true;
                    return state.is(TagKey.create(net.minecraft.core.registries.Registries.BLOCK, tagId));
                }
                Pattern p = pattern();
                if (!pick.isEmpty() && pick.getTags().anyMatch(t -> p.matcher(t.location().toString()).matches())) return true;
                return state.getTags().anyMatch(t -> p.matcher(t.location().toString()).matches());
            }
        }
        return false;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("T", type.name());
        t.putString("V", value);
        return t;
    }

    public static MinerFilter load(CompoundTag t) {
        try {
            return new MinerFilter(Type.valueOf(t.getString("T")), t.getString("V"));
        } catch (Exception e) {
            return null;
        }
    }
}
