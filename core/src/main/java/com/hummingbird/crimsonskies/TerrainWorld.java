package com.hummingbird.crimsonskies;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Seeded, chunked terrain for the free-flight test area.
 *
 * Geometry is generated from a continuous multi-octave value-noise height
 * function. Only nearby chunks are kept in memory; each chunk combines its
 * terrain, river surface, trees and volcanic details into one Model.
 */
public final class TerrainWorld implements Disposable {
    private static final int CHUNK_SIZE = 420;
    private static final int GRID = 18;
    private static final int CHUNK_RADIUS = 3;
    private static final float SEA_LEVEL = 0f;
    private static final float RIVER_LEVEL = 2.2f;
    private static final float VOLCANO_CELL = 1420f;

    private static final long TERRAIN_SEED = 0x4C534B59534B4945L;
    private static boolean hydraulicMiningActive;

    private final Map<Long, TerrainChunk> chunks = new HashMap<>();
    private boolean preparedMiningMode = hydraulicMiningActive;
    private final Model oceanModel;
    private final ModelInstance oceanInstance;
    private final Material whiteMaterial = new Material(ColorAttribute.createDiffuse(Color.WHITE));
    private final Texture terrainTexture;
    private final Material terrainMaterial;
    private final Material oceanMaterial = new Material(ColorAttribute.createDiffuse(new Color(0.025f, 0.24f, 0.36f, 1f)));

    private final Color vertexColor = new Color();
    private final MeshPartBuilder.VertexInfo vertexInfo = new MeshPartBuilder.VertexInfo();
    private final Matrix4 vertexTransform = new Matrix4();

    public TerrainWorld() {
        terrainTexture = createRetroGroundTexture();
        terrainMaterial = new Material(ColorAttribute.createDiffuse(Color.WHITE),
            TextureAttribute.createDiffuse(terrainTexture));
        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        oceanModel = builder.createBox(CHUNK_SIZE * 10f, 1f, CHUNK_SIZE * 10f, oceanMaterial, attributes);
        oceanInstance = new ModelInstance(oceanModel);
    }

    public static void setHydraulicMiningActive(boolean active) {
        hydraulicMiningActive = active;
    }

    public static boolean isHydraulicMiningActive() {
        return hydraulicMiningActive;
    }

    /**
     * A tiny nearest-filtered tile gives the terrain a late-90s PC/console
     * texture treatment. Per-vertex biome colours tint the grayscale texels.
     */
    private Texture createRetroGroundTexture() {
        Pixmap pixels = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        Random random = new Random(TERRAIN_SEED ^ 0x5A17C0DEL);
        for (int y = 0; y < 64; y += 2) {
            for (int x = 0; x < 64; x += 2) {
                float grain = 0.76f + random.nextFloat() * 0.43f;
                if (random.nextFloat() < 0.10f) grain *= 0.64f;
                int shade = MathUtils.clamp((int)(grain * 255f), 70, 255);
                pixels.setColor(shade / 255f, shade / 255f, shade / 255f, 1f);
                pixels.fillRectangle(x, y, 2, 2);
            }
        }
        Texture texture = new Texture(pixels);
        pixels.dispose();
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        return texture;
    }

    /** Continuous height function used to generate the terrain mesh vertices. */
    public static float heightAt(float worldX, float worldZ) {
        float height = baseTerrainHeight(worldX, worldZ);
        float riverDistance = riverDistanceAt(worldX, worldZ);
        if (riverDistance < 43f) {
            float cut = 1f - riverDistance / 43f;
            height -= 38f * cut * cut;
            if (riverDistance < 8.5f) height = Math.min(height, -3.5f);
        }
        if (height > SEA_LEVEL && height < 20f) height *= 0.58f;

        if (hydraulicMiningActive && isHydraulicMiningZone(worldX, worldZ)) {
            float centre = mineMainChannelX(worldZ);
            float mainDistance = Math.abs(worldX - centre);
            float leftDistance = Math.abs(worldX - (-340f + 58f * MathUtils.sin(worldZ * 0.0013f)));
            float rightDistance = Math.abs(worldX - (365f + 82f * MathUtils.sin(worldZ * 0.0011f + 1.4f)));
            float mainCut = 76f * gaussian(mainDistance, 118f);
            float leftCut = 43f * gaussian(leftDistance, 78f);
            float rightCut = 48f * gaussian(rightDistance, 88f);
            float pitA = 48f * gaussian(distance(worldX, worldZ, -585f, -2180f), 250f);
            float pitB = 54f * gaussian(distance(worldX, worldZ, 610f, -3420f), 285f);
            float tailings = 27f * gaussian(mainDistance - 245f, 82f)
                + 18f * gaussian(leftDistance - 170f, 57f)
                + 20f * gaussian(rightDistance - 185f, 64f);
            float disturbed = height + tailings - Math.max(mainCut, Math.max(leftCut, rightCut))
                - Math.max(pitA, pitB);
            height = height + (disturbed - height) * hydraulicMiningMask(worldX, worldZ);
            // Keep the worked valley above the regional water plane; the cut
            // shelves still fall sharply away from untouched ground.
            height = Math.max(4.5f, height);
        }
        return height;
    }

    private static float mineMainChannelX(float z) {
        return 145f * (float)Math.sin((z + 650f) * 0.00112f)
            + 58f * (float)Math.sin(z * 0.00265f);
    }

    private static float hydraulicMiningMask(float x, float z) {
        float along = clamp((-z - 620f) / 360f, 0f, 1f)
            * clamp((4750f + z) / 480f, 0f, 1f);
        float across = clamp((1330f - Math.abs(x)) / 360f, 0f, 1f);
        return along * across;
    }

    public static boolean isHydraulicMiningZone(float x, float z) {
        return hydraulicMiningActive && hydraulicMiningMask(x, z) > 0.04f;
    }

    private static float gaussian(float distance, float width) {
        float value = distance / width;
        return (float)Math.exp(-0.5f * value * value);
    }

    /**
     * Sample the exact piecewise-planar surface drawn by the terrain mesh.
     * Continuous noise can place an invisible ridge above a rendered triangle.
     */
    public static float renderedHeightAt(float worldX, float worldZ) {
        float step = CHUNK_SIZE / (float)GRID;
        int cellX = floor(worldX / step);
        int cellZ = floor(worldZ / step);
        float x0 = cellX * step;
        float z0 = cellZ * step;
        float fx = clamp((worldX - x0) / step, 0f, 1f);
        float fz = clamp((worldZ - z0) / step, 0f, 1f);

        float h00 = heightAt(x0, z0);
        float h10 = heightAt(x0 + step, z0);
        float h01 = heightAt(x0, z0 + step);
        float h11 = heightAt(x0 + step, z0 + step);
        if (fx + fz <= 1f) {
            return h00 * (1f - fx - fz) + h10 * fx + h01 * fz;
        }
        return h10 * (1f - fz) + h01 * (1f - fx) + h11 * (fx + fz - 1f);
    }

    /** Visible top of land, ocean, or a generated river. */
    public static float surfaceHeightAt(float worldX, float worldZ) {
        float landHeight = renderedHeightAt(worldX, worldZ);
        if (landHeight > SEA_LEVEL) return landHeight;
        if (riverDistanceAt(worldX, worldZ) < 13f
            && baseTerrainHeight(worldX, worldZ) > 5f) return RIVER_LEVEL;
        return SEA_LEVEL;
    }

    /** Exact normal of the rendered terrain triangle, or world-up on water. */
    public static Vector3 surfaceNormalAt(float worldX, float worldZ, Vector3 out) {
        float step = CHUNK_SIZE / (float)GRID;
        int cellX = floor(worldX / step);
        int cellZ = floor(worldZ / step);
        float x0 = cellX * step;
        float z0 = cellZ * step;
        float fx = clamp((worldX - x0) / step, 0f, 1f);
        float fz = clamp((worldZ - z0) / step, 0f, 1f);

        if (renderedHeightAt(worldX, worldZ) <= SEA_LEVEL
            || (riverDistanceAt(worldX, worldZ) < 13f && baseTerrainHeight(worldX, worldZ) > 5f)) {
            return out.set(0f, 1f, 0f);
        }

        float h00 = heightAt(x0, z0);
        float h10 = heightAt(x0 + step, z0);
        float h01 = heightAt(x0, z0 + step);
        float h11 = heightAt(x0 + step, z0 + step);
        float slopeX;
        float slopeZ;
        if (fx + fz <= 1f) {
            slopeX = (h10 - h00) / step;
            slopeZ = (h01 - h00) / step;
        } else {
            slopeX = (h11 - h01) / step;
            slopeZ = (h11 - h10) / step;
        }
        return out.set(-slopeX, 1f, -slopeZ).nor();
    }

    private static float baseTerrainHeight(float x, float z) {
        float continent = fbm(x * 0.00046f, z * 0.00046f, 4, 17);
        float broadHills = fbm(x * 0.00225f, z * 0.00225f, 4, 29);
        float detail = fbm(x * 0.0088f, z * 0.0088f, 2, 43);
        float ridgeNoise = 1f - Math.abs(valueNoise(x * 0.00172f, z * 0.00172f, 61));
        float mountainMask = smoothStep(-0.12f, 0.66f, continent);
        float ridges = (float)Math.pow(Math.max(0f, ridgeNoise), 2.75f) * 185f * mountainMask;
        float height = 14f + continent * 23f + broadHills * 14f + detail * 3.2f + ridges;

        // A guaranteed landmark near the initial test area plus a deterministic
        // grid of additional volcanoes across the procedurally generated world.
        height = Math.max(height, volcanoHeight(x, z, 560f, -470f, 280f));
        int cellX = floor(x / VOLCANO_CELL);
        int cellZ = floor(z / VOLCANO_CELL);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                float centerX = volcanoCenterX(cellX + dx, cellZ + dz);
                float centerZ = volcanoCenterZ(cellX + dx, cellZ + dz);
                float radius = volcanoRadius(cellX + dx, cellZ + dz);
                height = Math.max(height, volcanoHeight(x, z, centerX, centerZ, radius));
            }
        }
        return height;
    }

    private static float volcanoHeight(float x, float z, float centerX, float centerZ, float radius) {
        float dx = x - centerX;
        float dz = z - centerZ;
        float distance = (float)Math.sqrt(dx * dx + dz * dz);
        if (distance >= radius) return -10000f;
        float t = 1f - distance / radius;
        float cone = 230f * (float)Math.pow(t, 1.38f);
        if (distance < 29f) {
            cone -= 58f * (1f - distance / 29f);
        } else if (distance < 48f) {
            cone += 11f * (1f - (distance - 29f) / 19f);
        }
        return 18f + cone;
    }

    private static float volcanoDistanceAt(float x, float z) {
        float best = distance(x, z, 560f, -470f);
        int cellX = floor(x / VOLCANO_CELL);
        int cellZ = floor(z / VOLCANO_CELL);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                best = Math.min(best, distance(x, z,
                    volcanoCenterX(cellX + dx, cellZ + dz),
                    volcanoCenterZ(cellX + dx, cellZ + dz)));
            }
        }
        return best;
    }

    private static float volcanoCenterX(int cellX, int cellZ) {
        return (cellX + 0.5f) * VOLCANO_CELL + hash01(cellX, cellZ, 101) * 495f - 247.5f;
    }

    private static float volcanoCenterZ(int cellX, int cellZ) {
        return (cellZ + 0.5f) * VOLCANO_CELL + hash01(cellX, cellZ, 211) * 495f - 247.5f;
    }

    private static float volcanoRadius(int cellX, int cellZ) {
        return 220f + hash01(cellX, cellZ, 307) * 80f;
    }

    private static float riverDistanceAt(float x, float z) {
        float mainRiverZ = 115f * (float)Math.sin(x * 0.00135f)
            + 43f * (float)Math.sin(x * 0.00375f + 0.8f)
            + 24f * valueNoise(x * 0.0021f, 13.7f, 401);
        float tributaryX = 500f + 135f * (float)Math.sin(z * 0.00112f + 0.7f)
            + 42f * (float)Math.sin(z * 0.0034f + 1.3f);
        return Math.min(Math.abs(z - mainRiverZ), Math.abs(x - tributaryX));
    }

    private static float fbm(float x, float z, int octaves, int seed) {
        float sum = 0f;
        float amplitude = 0.5f;
        float frequency = 1f;
        float normalization = 0f;
        for (int i = 0; i < octaves; i++) {
            sum += valueNoise(x * frequency, z * frequency, seed + i * 97) * amplitude;
            normalization += amplitude;
            amplitude *= 0.5f;
            frequency *= 2.03f;
        }
        return sum / normalization;
    }

    private static float valueNoise(float x, float z, int seed) {
        int x0 = floor(x);
        int z0 = floor(z);
        int x1 = x0 + 1;
        int z1 = z0 + 1;
        float tx = smooth(x - x0);
        float tz = smooth(z - z0);
        float a = lerp(hashSigned(x0, z0, seed), hashSigned(x1, z0, seed), tx);
        float b = lerp(hashSigned(x0, z1, seed), hashSigned(x1, z1, seed), tx);
        return lerp(a, b, tz);
    }

    private static float hashSigned(int x, int z, int seed) {
        long n = TERRAIN_SEED ^ ((long)x * 0x9E3779B185EBCA87L)
            ^ ((long)z * 0xC2B2AE3D27D4EB4FL) ^ ((long)seed * 0x165667B19E3779F9L);
        n ^= n >>> 30;
        n *= 0xBF58476D1CE4E5B9L;
        n ^= n >>> 27;
        n *= 0x94D049BB133111EBL;
        n ^= n >>> 31;
        return ((n & 0xFFFFFFL) / 8388607.5f) - 1f;
    }

    private static float hash01(int x, int z, int seed) {
        return (hashSigned(x, z, seed) + 1f) * 0.5f;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float smoothStep(float edge0, float edge1, float value) {
        float t = clamp((value - edge0) / (edge1 - edge0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static int floor(float value) {
        return (int)Math.floor(value);
    }

    private static float distance(float x, float z, float centerX, float centerZ) {
        float dx = x - centerX;
        float dz = z - centerZ;
        return (float)Math.sqrt(dx * dx + dz * dz);
    }

    /** Build newly visible chunks before ModelBatch begins queuing renderables. */
    public void prepare(float playerX, float playerZ) {
        if (preparedMiningMode != hydraulicMiningActive) {
            for (TerrainChunk chunk : chunks.values()) chunk.model.dispose();
            chunks.clear();
            preparedMiningMode = hydraulicMiningActive;
        }
        int centerChunkX = floor(playerX / CHUNK_SIZE);
        int centerChunkZ = floor(playerZ / CHUNK_SIZE);
        ensureChunks(centerChunkX, centerChunkZ);
    }

    /** Draws the ocean and the already-prepared nearby terrain chunks. */
    public void render(ModelBatch batch, Environment environment, float playerX, float playerZ) {
        oceanInstance.transform.setToTranslation(playerX, -0.5f, playerZ);
        batch.render(oceanInstance, environment);
        for (TerrainChunk chunk : chunks.values()) {
            batch.render(chunk.instance, environment);
        }
    }

    private void ensureChunks(int centerX, int centerZ) {
        for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
            for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
                int chunkX = centerX + dx;
                int chunkZ = centerZ + dz;
                long key = chunkKey(chunkX, chunkZ);
                if (!chunks.containsKey(key)) chunks.put(key, buildChunk(chunkX, chunkZ));
            }
        }

        Iterator<Map.Entry<Long, TerrainChunk>> iterator = chunks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, TerrainChunk> entry = iterator.next();
            TerrainChunk chunk = entry.getValue();
            if (Math.abs(chunk.chunkX - centerX) > CHUNK_RADIUS
                || Math.abs(chunk.chunkZ - centerZ) > CHUNK_RADIUS) {
                chunk.model.dispose();
                iterator.remove();
            }
        }
    }

    private TerrainChunk buildChunk(int chunkX, int chunkZ) {
        float originX = chunkX * CHUNK_SIZE;
        float originZ = chunkZ * CHUNK_SIZE;
        float step = CHUNK_SIZE / (float)GRID;
        short[][] vertices = new short[GRID + 1][GRID + 1];
        float[][] heights = new float[GRID + 1][GRID + 1];

        ModelBuilder builder = new ModelBuilder();
        long attributes = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal
            | VertexAttributes.Usage.ColorUnpacked;
        builder.begin();

        long groundAttributes = attributes | VertexAttributes.Usage.TextureCoordinates;
        MeshPartBuilder ground = builder.part("terrain", GL20.GL_TRIANGLES, groundAttributes, terrainMaterial);
        for (int z = 0; z <= GRID; z++) {
            for (int x = 0; x <= GRID; x++) {
                float worldX = originX + x * step;
                float worldZ = originZ + z * step;
                float height = heightAt(worldX, worldZ);
                heights[z][x] = height;

                float slopeX = heightAt(worldX + 5f, worldZ) - heightAt(worldX - 5f, worldZ);
                float slopeZ = heightAt(worldX, worldZ + 5f) - heightAt(worldX, worldZ - 5f);
                float nx = -slopeX;
                float ny = 10f;
                float nz = -slopeZ;
                float inverseLength = 1f / (float)Math.sqrt(nx * nx + ny * ny + nz * nz);

                chooseGroundColor(worldX, worldZ, height, ny * inverseLength);
                vertexInfo.setPos(worldX, height, worldZ)
                    .setNor(nx * inverseLength, ny * inverseLength, nz * inverseLength)
                    .setUV(worldX / 22f, worldZ / 22f)
                    .setCol(vertexColor);
                vertices[z][x] = ground.vertex(vertexInfo);
            }
        }

        for (int z = 0; z < GRID; z++) {
            for (int x = 0; x < GRID; x++) {
                short a = vertices[z][x];
                short b = vertices[z][x + 1];
                short c = vertices[z + 1][x + 1];
                short d = vertices[z + 1][x];
                ground.triangle(a, d, b);
                ground.triangle(b, d, c);
            }
        }

        addShorelineFoam(builder, attributes, originX, originZ, step, heights);
        addRiverWater(builder, attributes, originX, originZ, step);
        addTrees(builder, attributes, originX, originZ, step);
        addVolcanoDetails(builder, attributes, chunkX, chunkZ);
        addHydraulicMiningStructures(builder, attributes, originX, originZ);

        Model model = builder.end();
        TerrainChunk chunk = new TerrainChunk(chunkX, chunkZ, model);
        return chunk;
    }

    private void chooseGroundColor(float x, float z, float height, float normalY) {
        float variation = valueNoise(x * 0.018f, z * 0.018f, 701) * 0.035f;
        float volcanoDistance = volcanoDistanceAt(x, z);
        if (isHydraulicMiningZone(x, z)) {
            float mainDistance = Math.abs(x - mineMainChannelX(z));
            float leftDistance = Math.abs(x - (-340f + 58f * MathUtils.sin(z * 0.0013f)));
            float rightDistance = Math.abs(x - (365f + 82f * MathUtils.sin(z * 0.0011f + 1.4f)));
            float channel = Math.min(mainDistance, Math.min(leftDistance, rightDistance));
            if (channel < 112f) {
                vertexColor.set(0.34f + variation, 0.27f + variation * 0.65f, 0.18f, 1f);
            } else if (channel < 310f) {
                vertexColor.set(0.43f + variation, 0.36f + variation, 0.25f + variation * 0.5f, 1f);
            } else {
                vertexColor.set(0.30f + variation, 0.27f + variation * 0.7f, 0.20f, 1f);
            }
            return;
        }
        if (volcanoDistance < 18f) {
            vertexColor.set(0.92f, 0.19f + variation, 0.035f, 1f);
        } else if (height > 174f) {
            vertexColor.set(0.78f + variation, 0.82f + variation, 0.84f + variation, 1f);
        } else if (height >= 0f && height < 3.5f) {
            vertexColor.set(0.62f + variation, 0.55f + variation, 0.39f + variation, 1f);
        } else if (height >= 3.5f && height < 8.5f) {
            vertexColor.set(0.86f + variation, 0.76f + variation, 0.55f + variation, 1f);
        } else if (height >= 8.5f && height < 16f) {
            vertexColor.set(0.34f + variation, 0.39f + variation, 0.22f + variation, 1f);
        } else if (normalY < 0.77f || height > 112f || volcanoDistance < 82f) {
            float rock = clamp(0.34f + variation, 0.27f, 0.43f);
            vertexColor.set(rock, rock * 1.04f, rock * 1.08f, 1f);
        } else {
            vertexColor.set(0.13f + variation, 0.34f + variation, 0.16f, 1f);
        }
    }

    /** Draw a pale surf line where generated land meets the ocean plane. */
    private void addShorelineFoam(ModelBuilder builder, long attributes,
                                  float originX, float originZ, float step, float[][] heights) {
        MeshPartBuilder foam = null;
        Color foamColor = new Color(0.68f, 0.88f, 0.86f, 1f);
        float[] crossX = new float[4];
        float[] crossZ = new float[4];

        for (int z = 0; z < GRID; z++) {
            for (int x = 0; x < GRID; x++) {
                float x0 = originX + x * step;
                float x1 = x0 + step;
                float z0 = originZ + z * step;
                float z1 = z0 + step;
                float h00 = heights[z][x];
                float h10 = heights[z][x + 1];
                float h11 = heights[z + 1][x + 1];
                float h01 = heights[z + 1][x];
                int count = 0;

                if ((h00 > SEA_LEVEL) != (h10 > SEA_LEVEL)) {
                    float t = (SEA_LEVEL - h00) / (h10 - h00);
                    crossX[count] = x0 + (x1 - x0) * t;
                    crossZ[count++] = z0;
                }
                if ((h10 > SEA_LEVEL) != (h11 > SEA_LEVEL)) {
                    float t = (SEA_LEVEL - h10) / (h11 - h10);
                    crossX[count] = x1;
                    crossZ[count++] = z0 + (z1 - z0) * t;
                }
                if ((h11 > SEA_LEVEL) != (h01 > SEA_LEVEL)) {
                    float t = (SEA_LEVEL - h11) / (h01 - h11);
                    crossX[count] = x1 + (x0 - x1) * t;
                    crossZ[count++] = z1;
                }
                if ((h01 > SEA_LEVEL) != (h00 > SEA_LEVEL)) {
                    float t = (SEA_LEVEL - h01) / (h00 - h01);
                    crossX[count] = x0;
                    crossZ[count++] = z1 + (z0 - z1) * t;
                }

                if (count == 2) {
                    if (foam == null) foam = builder.part("coastal-surf", GL20.GL_TRIANGLES, attributes, whiteMaterial);
                    addFoamStrip(foam, crossX[0], crossZ[0], crossX[1], crossZ[1], foamColor);
                } else if (count == 4) {
                    if (foam == null) foam = builder.part("coastal-surf", GL20.GL_TRIANGLES, attributes, whiteMaterial);
                    addFoamStrip(foam, crossX[0], crossZ[0], crossX[1], crossZ[1], foamColor);
                    addFoamStrip(foam, crossX[2], crossZ[2], crossX[3], crossZ[3], foamColor);
                }
            }
        }
    }

    private void addFoamStrip(MeshPartBuilder foam, float xA, float zA, float xB, float zB, Color color) {
        float dx = xB - xA;
        float dz = zB - zA;
        float length = (float)Math.sqrt(dx * dx + dz * dz);
        if (length < 0.01f) return;
        float nx = -dz / length * 1.15f;
        float nz = dx / length * 1.15f;
        vertexInfo.setPos(xA + nx, 0.12f, zA + nz).setNor(0f, 1f, 0f).setCol(color);
        short a = foam.vertex(vertexInfo);
        vertexInfo.setPos(xB + nx, 0.12f, zB + nz).setNor(0f, 1f, 0f).setCol(color);
        short b = foam.vertex(vertexInfo);
        vertexInfo.setPos(xB - nx, 0.12f, zB - nz).setNor(0f, 1f, 0f).setCol(color);
        short c = foam.vertex(vertexInfo);
        vertexInfo.setPos(xA - nx, 0.12f, zA - nz).setNor(0f, 1f, 0f).setCol(color);
        short d = foam.vertex(vertexInfo);
        foam.triangle(a, b, d);
        foam.triangle(b, c, d);
    }

    private void addRiverWater(ModelBuilder builder, long attributes, float originX, float originZ, float step) {
        int riverCells = 0;
        for (int z = 0; z < GRID; z++) {
            for (int x = 0; x < GRID; x++) {
                float centerX = originX + (x + 0.5f) * step;
                float centerZ = originZ + (z + 0.5f) * step;
                if (riverDistanceAt(centerX, centerZ) < 13f
                    && baseTerrainHeight(centerX, centerZ) > 5f) riverCells++;
            }
        }
        if (riverCells == 0) return;

        MeshPartBuilder water = builder.part("river-water", GL20.GL_TRIANGLES, attributes, whiteMaterial);
        Color waterColor = new Color(0.035f, 0.42f, 0.62f, 1f);
        for (int z = 0; z < GRID; z++) {
            for (int x = 0; x < GRID; x++) {
                float centerX = originX + (x + 0.5f) * step;
                float centerZ = originZ + (z + 0.5f) * step;
                if (riverDistanceAt(centerX, centerZ) >= 13f
                    || baseTerrainHeight(centerX, centerZ) <= 5f) continue;

                float x0 = originX + x * step;
                float x1 = x0 + step;
                float z0 = originZ + z * step;
                float z1 = z0 + step;
                vertexInfo.setPos(x0, RIVER_LEVEL, z0).setNor(0f, 1f, 0f).setCol(waterColor);
                short a = water.vertex(vertexInfo);
                vertexInfo.setPos(x1, RIVER_LEVEL, z0).setNor(0f, 1f, 0f).setCol(waterColor);
                short b = water.vertex(vertexInfo);
                vertexInfo.setPos(x1, RIVER_LEVEL, z1).setNor(0f, 1f, 0f).setCol(waterColor);
                short c = water.vertex(vertexInfo);
                vertexInfo.setPos(x0, RIVER_LEVEL, z1).setNor(0f, 1f, 0f).setCol(waterColor);
                short d = water.vertex(vertexInfo);
                water.triangle(a, d, b);
                water.triangle(b, d, c);
            }
        }
    }

    private void addHydraulicMiningStructures(ModelBuilder builder, long attributes,
                                              float originX, float originZ) {
        if (!hydraulicMiningActive) return;
        float[][] sites = {
            {-560f, -1180f}, {520f, -1780f}, {-650f, -2540f},
            {620f, -3150f}, {-180f, -3940f}
        };
        boolean any = false;
        for (float[] site : sites) if (insideChunk(site[0], site[1], originX, originZ)) any = true;
        if (!any) return;

        MeshPartBuilder machinery = builder.part("abandoned-hydraulic-monitors",
            GL20.GL_TRIANGLES, attributes, whiteMaterial);
        Color rust = new Color(0.30f, 0.19f, 0.10f, 1f);
        Color steel = new Color(0.19f, 0.23f, 0.23f, 1f);
        for (float[] site : sites) {
            float x = site[0], z = site[1];
            if (!insideChunk(x, z, originX, originZ)) continue;
            float ground = heightAt(x, z);
            machinery.setColor(rust);
            vertexTransform.setToTranslation(x, ground + 2.2f, z);
            machinery.setVertexTransform(vertexTransform);
            machinery.box(18f, 4.4f, 15f);
            machinery.setColor(steel);
            vertexTransform.setToTranslation(x, ground + 8f, z);
            machinery.setVertexTransform(vertexTransform);
            machinery.cylinder(1.25f, 8f, 1.25f, 8);
            vertexTransform.setToTranslation(x + 5f, ground + 8f, z)
                .rotate(Vector3.Z, 90f);
            machinery.setVertexTransform(vertexTransform);
            machinery.box(13f, 1.7f, 1.7f);
            vertexTransform.setToTranslation(x + 10.8f, ground + 8f, z)
                .rotate(Vector3.Z, 90f);
            machinery.setVertexTransform(vertexTransform);
            machinery.cone(2.2f, 5.5f, 2.2f, 8);
            machinery.setColor(rust);
            vertexTransform.setToTranslation(x - 5f, ground + 3.8f, z - 5f)
                .rotate(Vector3.Z, 90f);
            machinery.setVertexTransform(vertexTransform);
            machinery.box(1.2f, 9f, 1.2f);
            vertexTransform.setToTranslation(x - 5f, ground + 3.8f, z + 5f)
                .rotate(Vector3.Z, 90f);
            machinery.setVertexTransform(vertexTransform);
            machinery.box(1.2f, 9f, 1.2f);
        }

        MeshPartBuilder ponds = builder.part("mercury-coloured-tailings-ponds",
            GL20.GL_TRIANGLES, attributes, whiteMaterial);
        Color pond = new Color(0.19f, 0.31f, 0.28f, 1f);
        float[][] basins = {{-585f, -2180f, 118f}, {610f, -3420f, 132f}};
        for (float[] basin : basins) {
            float x = basin[0], z = basin[1], radius = basin[2];
            if (!insideChunk(x, z, originX, originZ)) continue;
            float waterY = heightAt(x, z) + 1.2f;
            ponds.setColor(pond);
            vertexInfo.setPos(x, waterY, z).setNor(0f, 1f, 0f).setCol(pond);
            short center = ponds.vertex(vertexInfo);
            short[] ring = new short[20];
            for (int i = 0; i < ring.length; i++) {
                float angle = (float)(Math.PI * 2.0 * i / ring.length);
                float wobble = 0.88f + 0.08f * (float)Math.sin(angle * 3f + x);
                vertexInfo.setPos(x + (float)Math.cos(angle) * radius * wobble, waterY,
                    z + (float)Math.sin(angle) * radius * wobble)
                    .setNor(0f, 1f, 0f).setCol(pond);
                ring[i] = ponds.vertex(vertexInfo);
            }
            for (int i = 0; i < ring.length; i++) {
                ponds.triangle(center, ring[(i + 1) % ring.length], ring[i]);
            }
        }
    }

    private void addTrees(ModelBuilder builder, long attributes, float originX, float originZ, float step) {
        List<TreePlacement> trees = new java.util.ArrayList<>();
        Random random = new Random((((long)(originX / CHUNK_SIZE)) << 32)
            ^ (long)(originZ / CHUNK_SIZE) ^ TERRAIN_SEED);

        for (int i = 0; i < 52; i++) {
            if (random.nextFloat() > 0.70f) continue;
            float x = originX + 12f + random.nextFloat() * (CHUNK_SIZE - 24f);
            float z = originZ + 12f + random.nextFloat() * (CHUNK_SIZE - 24f);
            if (isHydraulicMiningZone(x, z)) continue;
            float ground = heightAt(x, z);
            if (ground < 9f || ground > 92f || riverDistanceAt(x, z) < 30f) continue;
            float slopeX = heightAt(x + 8f, z) - heightAt(x - 8f, z);
            float slopeZ = heightAt(x, z + 8f) - heightAt(x, z - 8f);
            if ((float)Math.sqrt(slopeX * slopeX + slopeZ * slopeZ) > 15f) continue;
            trees.add(new TreePlacement(x, z, ground,
                0.72f + random.nextFloat() * 0.58f, random.nextFloat() * 360f));
        }
        if (trees.isEmpty()) return;

        Color trunkColor = new Color(0.28f, 0.15f, 0.075f, 1f);
        Color leafColor = new Color(0.055f, 0.22f, 0.09f, 1f);

        // Build each material part in sequence. ModelBuilder can reuse the same
        // MeshBuilder for identical vertex layouts, so do not retain two part
        // references at once.
        MeshPartBuilder trunks = builder.part("tree-trunks", GL20.GL_TRIANGLES, attributes, whiteMaterial);
        trunks.setColor(trunkColor);
        for (TreePlacement tree : trees) {
            vertexTransform.setToTranslation(tree.x, tree.ground + 3.6f * tree.scale, tree.z)
                .rotate(Vector3.Y, tree.yaw).scale(tree.scale, tree.scale, tree.scale);
            trunks.setVertexTransform(vertexTransform);
            trunks.cylinder(1.35f, 7.2f, 1.35f, 5);
        }

        MeshPartBuilder crowns = builder.part("tree-crowns", GL20.GL_TRIANGLES, attributes, whiteMaterial);
        crowns.setColor(leafColor);
        for (TreePlacement tree : trees) {
            vertexTransform.setToTranslation(tree.x, tree.ground + 10.5f * tree.scale, tree.z)
                .rotate(Vector3.Y, tree.yaw).scale(tree.scale, tree.scale, tree.scale);
            crowns.setVertexTransform(vertexTransform);
            crowns.cone(9.5f, 16f, 9.5f, 6);
            vertexTransform.setToTranslation(tree.x, tree.ground + 16.5f * tree.scale, tree.z)
                .rotate(Vector3.Y, tree.yaw).scale(tree.scale * 0.72f, tree.scale * 0.72f, tree.scale * 0.72f);
            crowns.setVertexTransform(vertexTransform);
            crowns.cone(7f, 12f, 7f, 6);
        }
    }

    private void addVolcanoDetails(ModelBuilder builder, long attributes, int chunkX, int chunkZ) {
        float originX = chunkX * CHUNK_SIZE;
        float originZ = chunkZ * CHUNK_SIZE;
        List<VolcanoPlacement> volcanoes = new java.util.ArrayList<>();
        int baseCellX = floor(originX / VOLCANO_CELL);
        int baseCellZ = floor(originZ / VOLCANO_CELL);
        for (int cellZ = baseCellZ - 1; cellZ <= baseCellZ + 1; cellZ++) {
            for (int cellX = baseCellX - 1; cellX <= baseCellX + 1; cellX++) {
                float centerX = volcanoCenterX(cellX, cellZ);
                float centerZ = volcanoCenterZ(cellX, cellZ);
                if (insideChunk(centerX, centerZ, originX, originZ)) {
                    volcanoes.add(new VolcanoPlacement(centerX, centerZ));
                }
            }
        }
        if (insideChunk(560f, -470f, originX, originZ)) {
            volcanoes.add(new VolcanoPlacement(560f, -470f));
        }
        if (volcanoes.isEmpty()) return;

        Color lavaColor = new Color(1f, 0.19f, 0.025f, 1f);
        MeshPartBuilder lava = builder.part("volcano-lava", GL20.GL_TRIANGLES, attributes, whiteMaterial);
        lava.setColor(lavaColor);
        for (VolcanoPlacement volcano : volcanoes) {
            float centerY = heightAt(volcano.x, volcano.z) + 1.8f;
            vertexInfo.setPos(volcano.x, centerY, volcano.z).setNor(0f, 1f, 0f).setCol(lavaColor);
            short center = lava.vertex(vertexInfo);
            short[] ring = new short[12];
            for (int i = 0; i < ring.length; i++) {
                float angle = (float)(Math.PI * 2.0 * i / ring.length);
                vertexInfo.setPos(volcano.x + (float)Math.cos(angle) * 17f, centerY,
                    volcano.z + (float)Math.sin(angle) * 17f).setNor(0f, 1f, 0f).setCol(lavaColor);
                ring[i] = lava.vertex(vertexInfo);
            }
            for (int i = 0; i < ring.length; i++) lava.triangle(center, ring[(i + 1) % ring.length], ring[i]);
        }

        // Translucent ash is one continuous, wind-sheared mesh per volcano,
        // not a few opaque spheres stacked over the crater.
        Material smokeMaterial = new Material(
            ColorAttribute.createDiffuse(Color.WHITE),
            new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 0.76f),
            com.badlogic.gdx.graphics.g3d.attributes.IntAttribute.createCullFace(GL20.GL_NONE));
        MeshPartBuilder smoke = builder.part("volcano-ash-plume",
            GL20.GL_TRIANGLES, attributes, smokeMaterial);
        for (VolcanoPlacement volcano : volcanoes) {
            float centerY = heightAt(volcano.x, volcano.z) + 1.8f;
            addVolcanoSmokePlume(smoke, volcano, centerY);
        }
    }

    /**
     * Builds an irregular rising ash column. Each horizontal cross-section is
     * faceted and offset from the one below it, so the plume swells, tumbles
     * and leans downwind instead of reading as a stack of geometric balls.
     */
    private void addVolcanoSmokePlume(MeshPartBuilder smoke,
                                      VolcanoPlacement volcano, float groundY) {
        final float[] heights = {
            18f, 34f, 56f, 82f, 112f, 146f, 182f, 220f,
            258f, 296f, 332f, 366f, 396f
        };
        final float[] radiusX = {
            7f, 9f, 13f, 18f, 25f, 33f, 42f, 50f,
            56f, 57f, 51f, 39f, 23f
        };
        final float[] radiusZ = {
            7f, 8f, 11f, 15f, 21f, 28f, 35f, 41f,
            45f, 46f, 42f, 33f, 20f
        };
        final int segments = 10;
        short[][] rings = new short[heights.length][segments];

        // Fixed per-volcano phase keeps the mesh stable when terrain chunks
        // are rebuilt as the player moves around the world.
        float phase = MathUtils.sin(volcano.x * 0.0137f + volcano.z * 0.0071f) * 2.4f;
        float windX = 0.17f + 0.035f * MathUtils.sin(volcano.z * 0.002f);
        float windZ = -0.105f + 0.025f * MathUtils.cos(volcano.x * 0.0017f);

        for (int ring = 0; ring < heights.length; ring++) {
            float h = heights[ring];
            float t = ring / (float)(heights.length - 1);
            // A changing centreline gives the column a broad, turbulent lean.
            float centreX = volcano.x + windX * h
                + 13f * MathUtils.sin(ring * 0.78f + phase);
            float centreZ = volcano.z + windZ * h
                + 10f * MathUtils.cos(ring * 0.63f - phase);
            for (int segment = 0; segment < segments; segment++) {
                float angle = MathUtils.PI2 * segment / segments;
                float nx = MathUtils.cos(angle);
                float nz = MathUtils.sin(angle);
                float billow = 1f
                    + 0.105f * MathUtils.sin(angle * 3f + phase + ring * 0.78f)
                    + 0.060f * MathUtils.cos(angle * 5f - phase * 1.6f - ring * 0.47f)
                    + 0.035f * MathUtils.sin(angle * 7f + ring * 1.21f);
                float rx = radiusX[ring] * billow;
                float rz = radiusZ[ring] * billow;
                float y = groundY + h
                    + 3.5f * MathUtils.sin(angle * 2f + ring * 0.55f + phase);

                // Soot is dense and dark close to the vent, then thins and
                // cools into lighter ash around the feathered upper edge.
                float shade = 0.17f + 0.13f * t
                    + 0.025f * MathUtils.sin(angle * 3f + ring * 0.6f);
                float alpha = 0.78f - 0.48f * t;
                Color vertexColor = new Color(
                    shade * 0.96f, shade, shade * 1.04f, alpha);
                Vector3 normal = new Vector3(nx * 0.88f, 0.24f, nz * 0.88f).nor();
                vertexInfo.setPos(centreX + nx * rx, y, centreZ + nz * rz)
                    .setNor(normal).setCol(vertexColor);
                rings[ring][segment] = smoke.vertex(vertexInfo);
            }
        }

        // Join the rings with alternating diagonals. Facet changes break up
        // the silhouette and catch the sunset light without round billboards.
        for (int ring = 0; ring < heights.length - 1; ring++) {
            for (int segment = 0; segment < segments; segment++) {
                int next = (segment + 1) % segments;
                short a = rings[ring][segment];
                short b = rings[ring][next];
                short c = rings[ring + 1][next];
                short d = rings[ring + 1][segment];
                if (((ring + segment) & 1) == 0) {
                    smoke.triangle(a, b, c);
                    smoke.triangle(a, c, d);
                } else {
                    smoke.triangle(a, b, d);
                    smoke.triangle(b, c, d);
                }
            }
        }

        // Cap the top with a small irregular ash crown rather than a flat cut.
        float topY = groundY + 416f;
        float topX = volcano.x + windX * 416f + 13f * MathUtils.sin(12f * 0.78f + phase);
        float topZ = volcano.z + windZ * 416f + 10f * MathUtils.cos(12f * 0.63f - phase);
        Color crownColor = new Color(0.31f, 0.32f, 0.34f, 0.18f);
        vertexInfo.setPos(topX, topY, topZ).setNor(0f, 1f, 0f).setCol(crownColor);
        short crown = smoke.vertex(vertexInfo);
        int last = heights.length - 1;
        for (int segment = 0; segment < segments; segment++) {
            int next = (segment + 1) % segments;
            smoke.triangle(rings[last][segment], rings[last][next], crown);
        }
    }

    private static boolean insideChunk(float x, float z, float originX, float originZ) {
        return x >= originX && x < originX + CHUNK_SIZE
            && z >= originZ && z < originZ + CHUNK_SIZE;
    }

    private static final class TreePlacement {
        final float x, z, ground, scale, yaw;
        TreePlacement(float x, float z, float ground, float scale, float yaw) {
            this.x = x; this.z = z; this.ground = ground; this.scale = scale; this.yaw = yaw;
        }
    }

    private static final class VolcanoPlacement {
        final float x, z;
        VolcanoPlacement(float x, float z) { this.x = x; this.z = z; }
    }

    private static long chunkKey(int x, int z) {
        return (((long)x) << 32) ^ (z & 0xffffffffL);
    }

    @Override
    public void dispose() {
        for (TerrainChunk chunk : chunks.values()) chunk.model.dispose();
        chunks.clear();
        oceanModel.dispose();
        terrainTexture.dispose();
    }

    private static final class TerrainChunk {
        final int chunkX;
        final int chunkZ;
        final Model model;
        final ModelInstance instance;

        TerrainChunk(int chunkX, int chunkZ, Model model) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.model = model;
            instance = new ModelInstance(model);
        }
    }
}
