package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

final class VfxEffect {
    private static final Map<String, String> STICKY = Map.of(
            "poison_glob", "sticky_glob", "poison_lobe", "sticky_lobe", "poison_film", "sticky_film",
            "poison_cloud", "sticky_cloud", "poison_vapor", "sticky_vapor", "poison_drop", "sticky_drop",
            "poison_streak", "sticky_streak", "poison_spark", "sticky_spark", "poison_spore", "sticky_spore");
    private static final Map<String, Optional<VfxEffect>> LOADED = new HashMap<>();

    enum Shape { POINT, SPHERE, DISC }

    enum Aim { OUTWARDS, INWARDS, CUSTOM }

    enum Facing {
        CAMERA, LOOKAT_Y, EMITTER_XZ, EMITTER_XY, EMITTER_YZ, DIRECTION_X, DIRECTION_Y, DIRECTION_Z, LOOKAT_DIRECTION;

        static Facing of(String mode) {
            return switch (mode) {
                case "lookat_y", "rotate_y" -> LOOKAT_Y;
                case "emitter_transform_xz" -> EMITTER_XZ;
                case "emitter_transform_xy" -> EMITTER_XY;
                case "emitter_transform_yz" -> EMITTER_YZ;
                case "direction_x" -> DIRECTION_X;
                case "direction_y" -> DIRECTION_Y;
                case "direction_z" -> DIRECTION_Z;
                case "lookat_direction" -> LOOKAT_DIRECTION;
                default -> CAMERA;
            };
        }

        boolean flat() {
            return this == EMITTER_XZ || this == EMITTER_XY || this == EMITTER_YZ || this == DIRECTION_Z;
        }
    }

    record Flipbook(Molang.Expr[] base, float sizeU, float sizeV, float stepU, float stepV, float fps, Molang.Expr max, boolean stretch, boolean loop) {
    }

    record Collision(float restitution, boolean expire, Molang.Expr enabled) {
    }

    record Gradient(Molang.Expr at, double[] stops, float[][] colors) {
        void sample(double[] scope, float[] out) {
            double p = this.at.eval(scope);
            int last = this.stops.length - 1;
            int high = 0;
            while (high < last && p > this.stops[high]) {
                high++;
            }
            int low = Math.max(0, high - 1);
            double span = this.stops[high] - this.stops[low];
            float f = span <= 0.0D ? 0.0F : (float) Math.max(0.0D, Math.min(1.0D, (p - this.stops[low]) / span));
            for (int i = 0; i < 4; i++) {
                out[i] = this.colors[low][i] + (this.colors[high][i] - this.colors[low][i]) * f;
            }
        }
    }

    final TextureAtlasSprite sprite;
    final boolean snowstorm;
    final boolean ground;
    final VfxRenderType renderType;
    final boolean lit;
    final boolean localPosition;
    final boolean localRotation;
    @Nullable final Molang.Expr rate;
    @Nullable final Molang.Expr maxParticles;
    @Nullable final Molang.Expr burst;
    final Molang.Expr active;
    final Shape shape;
    final Molang.Expr[] offset;
    final Molang.Expr radius;
    final boolean surfaceOnly;
    @Nullable final Molang.Expr[] planeNormal;
    final Aim aim;
    @Nullable final Molang.Expr[] aimDirection;
    @Nullable final Molang.Expr speed;
    @Nullable final Molang.Expr[] velocity;
    final Molang.Expr life;
    @Nullable final Molang.Expr expire;
    @Nullable final Molang.Expr spin;
    @Nullable final Molang.Expr spinRate;
    @Nullable final Molang.Expr[] acceleration;
    final Molang.Expr drag;
    final Molang.Expr spinAcceleration;
    final Molang.Expr spinDrag;
    @Nullable final Molang.Expr[] relative;
    @Nullable final Molang.Expr rotation;
    @Nullable final Collision collision;
    final Molang.Expr[] size;
    final Facing facing;
    @Nullable final Molang.Expr[] customDirection;
    final float textureWidth;
    final float textureHeight;
    @Nullable final Molang.Expr[] uv;
    @Nullable final Molang.Expr[] uvSize;
    @Nullable final Flipbook flipbook;
    @Nullable final Molang.Expr[] color;
    @Nullable final Gradient gradient;
    @Nullable final double[] killPlane;

    VfxEffect(JsonObject effect, @Nullable TextureAtlasSprite sprite) {
        JsonObject parts = effect.getAsJsonObject("components");
        this.sprite = sprite;
        this.snowstorm = flag(effect, "antarchy_snowstorm");
        this.ground = flag(effect, "antarchy_ground");
        JsonObject look = effect.getAsJsonObject("description").getAsJsonObject("basic_render_parameters");
        String texture = look.get("texture").getAsString();
        String textureName = texture.substring(texture.lastIndexOf('/') + 1);
        this.renderType = this.ground ? VfxRenderType.ground(textureName) : VfxRenderType.of(textureName, "particles_add".equals(text(look, "material")));
        this.lit = !flag(effect, "antarchy_bright") && VfxRenderType.lit(textureName, this.renderType);
        JsonObject local = part(parts, "emitter_local_space");
        this.localPosition = flag(local, "position");
        this.localRotation = flag(local, "rotation");
        JsonObject steady = part(parts, "emitter_rate_steady");
        this.rate = steady.size() == 0 ? null : expr(steady, "spawn_rate", 1.0D);
        this.maxParticles = steady.size() == 0 ? null : expr(steady, "max_particles", 50.0D);
        JsonObject instant = part(parts, "emitter_rate_instant");
        this.burst = instant.size() == 0 ? null : expr(instant, "num_particles", 10.0D);
        JsonObject lifetime = parts.has("minecraft:emitter_lifetime_once") ? part(parts, "emitter_lifetime_once") : part(parts, "emitter_lifetime_looping");
        this.active = expr(lifetime, "active_time", 1.0D);
        JsonObject sphere = part(parts, "emitter_shape_sphere");
        JsonObject disc = part(parts, "emitter_shape_disc");
        JsonObject custom = part(parts, "emitter_shape_custom");
        JsonObject shapeData = sphere.size() > 0 ? sphere : disc.size() > 0 ? disc : custom.size() > 0 ? custom : part(parts, "emitter_shape_point");
        this.shape = sphere.size() > 0 ? Shape.SPHERE : disc.size() > 0 ? Shape.DISC : Shape.POINT;
        this.offset = vector(shapeData.get("offset"), 3, 0.0D);
        this.radius = expr(shapeData, "radius", 1.0D);
        this.surfaceOnly = flag(shapeData, "surface_only");
        this.planeNormal = shapeData.has("plane_normal") ? vector(shapeData.get("plane_normal"), 3, 0.0D) : null;
        JsonElement direction = shapeData.get("direction");
        if (direction == null || direction.isJsonPrimitive() && direction.getAsString().equals("outwards")) {
            this.aim = Aim.OUTWARDS;
            this.aimDirection = null;
        } else if (direction.isJsonPrimitive() && direction.getAsString().equals("inwards")) {
            this.aim = Aim.INWARDS;
            this.aimDirection = null;
        } else {
            this.aim = Aim.CUSTOM;
            this.aimDirection = vector(direction, 3, 0.0D);
        }
        JsonElement initialSpeed = parts.get("minecraft:particle_initial_speed");
        this.speed = initialSpeed == null || !initialSpeed.isJsonArray() ? Molang.of(initialSpeed) : null;
        this.velocity = initialSpeed != null && initialSpeed.isJsonArray() ? vector(initialSpeed, 3, 0.0D) : null;
        JsonObject lifeData = part(parts, "particle_lifetime_expression");
        this.life = expr(lifeData, "max_lifetime", 1.0D);
        this.expire = lifeData.has("expiration_expression") ? Molang.of(lifeData.get("expiration_expression")) : null;
        JsonObject spinData = part(parts, "particle_initial_spin");
        this.spin = spinData.size() == 0 ? null : expr(spinData, "rotation", 0.0D);
        this.spinRate = spinData.size() == 0 ? null : expr(spinData, "rotation_rate", 0.0D);
        JsonObject dynamic = part(parts, "particle_motion_dynamic");
        boolean moves = parts.has("minecraft:particle_motion_dynamic");
        this.acceleration = moves ? vector(dynamic.get("linear_acceleration"), 3, 0.0D) : null;
        this.drag = expr(dynamic, "linear_drag_coefficient", 0.0D);
        this.spinAcceleration = expr(dynamic, "rotation_acceleration", 0.0D);
        this.spinDrag = expr(dynamic, "rotation_drag_coefficient", 0.0D);
        JsonObject parametric = part(parts, "particle_motion_parametric");
        this.relative = parametric.has("relative_position") ? vector(parametric.get("relative_position"), 3, 0.0D) : null;
        this.rotation = parametric.has("rotation") ? Molang.of(parametric.get("rotation")) : null;
        JsonObject collide = part(parts, "particle_motion_collision");
        this.collision = collide.size() == 0 ? null : new Collision(
                collide.has("coefficient_of_restitution") ? collide.get("coefficient_of_restitution").getAsFloat() : 0.0F,
                flag(collide, "expire_on_contact"), expr(collide, "enabled", 1.0D));
        JsonObject billboard = part(parts, "particle_appearance_billboard");
        this.size = vector(billboard.get("size"), 2, 0.1D);
        Facing facing = Facing.of(billboard.has("facing_camera_mode") ? billboard.get("facing_camera_mode").getAsString() : "rotate_xyz");
        this.facing = this.snowstorm && facing == Facing.LOOKAT_DIRECTION ? Facing.DIRECTION_X : facing;
        JsonObject aimData = billboard.has("direction") ? billboard.getAsJsonObject("direction") : new JsonObject();

        String aimMode = text(aimData, "mode");
        this.customDirection = ("custom".equals(aimMode) || "custom_direction".equals(aimMode)) && aimData.has("custom_direction")
                ? vector(aimData.get("custom_direction"), 3, 0.0D) : null;
        JsonObject uvData = billboard.has("uv") ? billboard.getAsJsonObject("uv") : new JsonObject();
        this.textureWidth = uvData.has("texture_width") ? uvData.get("texture_width").getAsFloat() : 16.0F;
        this.textureHeight = uvData.has("texture_height") ? uvData.get("texture_height").getAsFloat() : 16.0F;
        this.uv = uvData.has("uv") ? vector(uvData.get("uv"), 2, 0.0D) : null;
        this.uvSize = uvData.has("uv_size") ? vector(uvData.get("uv_size"), 2, 0.0D) : null;
        this.flipbook = uvData.has("flipbook") ? flipbook(uvData.getAsJsonObject("flipbook")) : null;
        JsonObject tint = part(parts, "particle_appearance_tinting");
        this.color = tint.has("color") && tint.get("color").isJsonArray() ? vector(tint.get("color"), 4, 1.0D) : null;
        this.gradient = tint.has("color") && tint.get("color").isJsonObject() ? gradient(tint.getAsJsonObject("color")) : null;
        this.killPlane = killPlane(parts.get("minecraft:particle_kill_plane"));
    }

    static void clearCache() {
        LOADED.clear();
    }

    @Nullable
    static VfxEffect get(String name, boolean sticky) {
        String key = sticky ? name + "#sticky" : name;
        Optional<VfxEffect> known = LOADED.get(key);
        if (known != null && (known.isEmpty() || known.get().ground || current(known.get().sprite))) {
            return known.orElse(null);
        }
        VfxEffect loaded = load(name, sticky);
        LOADED.put(key, Optional.ofNullable(loaded));
        return loaded;
    }

    private static boolean current(TextureAtlasSprite sprite) {
        return sprite(sprite.contents().name()) == sprite;
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return ((TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES)).getSprite(id);
    }

    @Nullable
    private static VfxEffect load(String name, boolean sticky) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(Antarchy.id("vfx/" + name + ".json"));
        if (resource.isEmpty()) {
            Antarchy.LOGGER.warn("Missing VFX effect {}", name);
            return null;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject effect = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("particle_effect");
            String texture = effect.getAsJsonObject("description").getAsJsonObject("basic_render_parameters").get("texture").getAsString();
            if (flag(effect, "antarchy_ground")) {
                return new VfxEffect(effect, null);
            }
            String folder = texture.substring(0, texture.lastIndexOf('/') + 1);
            String file = texture.substring(texture.lastIndexOf('/') + 1);
            String shown = sticky ? STICKY.getOrDefault(file, file) : file;
            return new VfxEffect(effect, sprite(Antarchy.id(folder + shown)));
        } catch (Exception e) {
            Antarchy.LOGGER.warn("Unable to read VFX effect {}", name, e);
            return null;
        }
    }

    private static Flipbook flipbook(JsonObject data) {
        JsonArray size = data.getAsJsonArray("size_UV");
        JsonArray step = data.has("step_UV") ? data.getAsJsonArray("step_UV") : null;
        return new Flipbook(vector(data.get("base_UV"), 2, 0.0D), size.get(0).getAsFloat(), size.get(1).getAsFloat(),
                step == null ? 0.0F : step.get(0).getAsFloat(), step == null ? 0.0F : step.get(1).getAsFloat(),
                data.has("frames_per_second") ? data.get("frames_per_second").getAsFloat() : 8.0F,
                expr(data, "max_frame", 1.0D), flag(data, "stretch_to_lifetime"), flag(data, "loop"));
    }

    private static Gradient gradient(JsonObject data) {
        List<Map.Entry<String, JsonElement>> keys = data.getAsJsonObject("gradient").entrySet().stream()
                .sorted(Comparator.comparingDouble(entry -> Double.parseDouble(entry.getKey()))).toList();
        double[] stops = new double[keys.size()];
        float[][] colors = new float[keys.size()][];
        for (int i = 0; i < stops.length; i++) {
            stops[i] = Double.parseDouble(keys.get(i).getKey());
            String hex = keys.get(i).getValue().getAsString().substring(1);
            long argb = Long.parseLong(hex, 16) | (hex.length() <= 6 ? 0xFF000000L : 0L);
            colors[i] = new float[]{(argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F, (argb >> 24 & 255) / 255.0F};
        }
        return new Gradient(Molang.of(data.get("interpolant")), stops, colors);
    }

    @Nullable
    private static double[] killPlane(@Nullable JsonElement element) {
        if (element == null || !element.isJsonArray()) {
            return null;
        }
        double[] plane = new double[4];
        for (int i = 0; i < plane.length; i++) {
            plane[i] = element.getAsJsonArray().get(i).getAsDouble();
        }
        return plane;
    }

    private static JsonObject part(JsonObject parts, String name) {
        JsonElement found = parts.get("minecraft:" + name);
        return found != null && found.isJsonObject() ? found.getAsJsonObject() : new JsonObject();
    }

    private static boolean flag(JsonObject data, String name) {
        return data.has(name) && data.get(name).getAsBoolean();
    }

    @Nullable
    private static String text(JsonObject data, String name) {
        return data.has(name) ? data.get(name).getAsString() : null;
    }

    private static Molang.Expr expr(JsonObject data, String name, double fallback) {
        return data.has(name) ? Molang.of(data.get(name)) : scope -> fallback;
    }

    private static Molang.Expr[] vector(@Nullable JsonElement element, int length, double fallback) {
        Molang.Expr[] out = new Molang.Expr[length];
        for (int i = 0; i < length; i++) {
            if (element == null) {
                out[i] = scope -> fallback;
            } else if (element.isJsonArray()) {
                JsonArray array = element.getAsJsonArray();
                out[i] = i < array.size() ? Molang.of(array.get(i)) : scope -> fallback;
            } else {
                out[i] = Molang.of(element);
            }
        }
        return out;
    }
}
