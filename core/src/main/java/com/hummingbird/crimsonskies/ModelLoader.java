package com.hummingbird.crimsonskies;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Minimal GLB reader: one Model per named node, with PBR base colour and texture. */
public final class ModelLoader {
    private static final int GLB_MAGIC = 0x46546C67;
    private static final int VERTEX_FLOATS = 8;

    private ModelLoader() {}

    public static final class Part {
        public final String name;
        public final Model model;
        public final Vector3 pivot;

        Part(String name, Model model, Vector3 pivot) {
            this.name = name;
            this.model = model;
            this.pivot = pivot;
        }
    }

    /** Returns every node of the file as a part, or null if the file is missing or invalid. */
    public static Array<Part> load(String path) {
        try {
            FileHandle file = Gdx.files.internal(path);
            if (file == null || !file.exists()) return null;
            return parse(file.readBytes());
        } catch (Throwable error) {
            Gdx.app.error("ModelLoader", "Could not load " + path, error);
            return null;
        }
    }

    public static Part find(Array<Part> parts, String name) {
        if (parts == null) return null;
        for (Part part : parts) if (part.name.equals(name)) return part;
        return null;
    }

    private static Array<Part> parse(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        if (data.length < 28 || buffer.getInt(0) != GLB_MAGIC) throw new IllegalArgumentException("Not a GLB file");
        int jsonLength = buffer.getInt(12);
        byte[] jsonBytes = new byte[jsonLength];
        System.arraycopy(data, 20, jsonBytes, 0, jsonLength);
        JsonValue root = new JsonReader().parse(new String(jsonBytes, StandardCharsets.UTF_8));
        JsonValue accessors = root.get("accessors");
        JsonValue views = root.get("bufferViews");
        JsonValue meshes = root.get("meshes");
        JsonValue nodes = root.get("nodes");
        if (nodes == null || meshes == null || accessors == null || views == null) return null;

        LoadContext context = new LoadContext(buffer.array(), buffer, 28 + jsonLength, accessors, views, root);
        Array<Part> parts = new Array<>();
        for (JsonValue node = nodes.child; node != null; node = node.next) {
            int meshIndex = node.getInt("mesh", -1);
            if (meshIndex < 0) continue;
            String name = node.getString("name", "part" + parts.size);
            Vector3 pivot = new Vector3();
            JsonValue translation = node.get("translation");
            if (translation != null) {
                pivot.set(translation.getFloat(0), translation.getFloat(1), translation.getFloat(2));
            }
            Model model = new Model();
            Node modelNode = new Node();
            modelNode.id = name;
            JsonValue primitives = meshes.get(meshIndex).get("primitives");
            for (JsonValue prim = primitives.child; prim != null; prim = prim.next) {
                int vertexCount = accessors.get(prim.get("attributes").getInt("POSITION")).getInt("count");
                if (vertexCount > 65535) continue;
                float[] vertices = context.readVertices(prim, vertexCount);
                short[] indices = context.readIndices(prim, vertexCount);
                if (indices.length == 0) continue;
                Mesh mesh = new Mesh(true, vertexCount, indices.length,
                    VertexAttribute.Position(), VertexAttribute.Normal(),
                    VertexAttribute.TexCoords(0));
                mesh.setVertices(vertices);
                mesh.setIndices(indices);
                Material material = context.material(prim.getInt("material", -1));
                MeshPart meshPart = new MeshPart(name + "-" + model.meshParts.size, mesh, 0,
                    indices.length, GL20.GL_TRIANGLES);
                model.manageDisposable(mesh);
                model.meshes.add(mesh);
                model.meshParts.add(meshPart);
                model.materials.add(material);
                modelNode.parts.add(new NodePart(meshPart, material));
            }
            if (modelNode.parts.size == 0) {
                model.dispose();
                continue;
            }
            model.nodes.add(modelNode);
            modelNode.calculateLocalTransform();
            modelNode.calculateWorldTransform();
            parts.add(new Part(name, model, pivot));
        }
        return parts.size == 0 ? null : parts;
    }

    private static float toSrgb(float linear) {
        return linear <= 0.0031308f ? linear * 12.92f
            : 1.055f * (float)Math.pow(linear, 1f / 2.4f) - 0.055f;
    }

    private static final class LoadContext {
        final byte[] data;
        final ByteBuffer buffer;
        final int binStart;
        final JsonValue accessors, views, root;
        final Map<Integer, Material> materials = new HashMap<>();
        final Map<Integer, Texture> textures = new HashMap<>();

        LoadContext(byte[] data, ByteBuffer buffer, int binStart, JsonValue accessors, JsonValue views,
                    JsonValue root) {
            this.data = data;
            this.buffer = buffer;
            this.binStart = binStart;
            this.accessors = accessors;
            this.views = views;
            this.root = root;
        }

        Material material(int index) {
            Material cached = index >= 0 ? materials.get(index) : null;
            if (cached != null) return cached;
            JsonValue materialsJson = root.get("materials");
            if (materialsJson == null || index < 0) {
                return new Material(ColorAttribute.createDiffuse(0.6f, 0.6f, 0.6f, 1f));
            }
            JsonValue json = materialsJson.get(index);
            String name = json.getString("name", "material" + index);
            float r = 1f, g = 1f, b = 1f, a = 1f;
            JsonValue pbr = json.get("pbrMetallicRoughness");
            if (pbr != null) {
                JsonValue factor = pbr.get("baseColorFactor");
                if (factor != null) {
                    r = factor.getFloat(0);
                    g = factor.getFloat(1);
                    b = factor.getFloat(2);
                    a = factor.getFloat(3);
                }
            }
            // glTF factors are linear; the default shader expects display-space colours.
            Material material = new Material(name, ColorAttribute.createDiffuse(toSrgb(r), toSrgb(g), toSrgb(b), a),
                ColorAttribute.createSpecular(0.34f, 0.36f, 0.40f, 1f));
            JsonValue textureRef = pbr == null ? null : pbr.get("baseColorTexture");
            if (textureRef != null) {
                Texture texture = texture(textureRef.getInt("index"));
                if (texture != null) material.set(TextureAttribute.createDiffuse(texture));
            }
            boolean blend = a < 0.999f || "BLEND".equals(json.getString("alphaMode", ""));
            if (blend) material.set(new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, a));
            boolean doubleSided = json.getBoolean("doubleSided", false);
            material.set(IntAttribute.createCullFace(doubleSided || blend ? GL20.GL_NONE : GL20.GL_BACK));
            String lower = name.toLowerCase();
            if (lower.contains("headlight")) material.set(ColorAttribute.createEmissive(0.50f, 0.44f, 0.30f, 1f));
            else if (lower.contains("taillight")) material.set(ColorAttribute.createEmissive(0.42f, 0.02f, 0.01f, 1f));
            else if (lower.contains("signal")) material.set(ColorAttribute.createEmissive(0.46f, 0.16f, 0.02f, 1f));
            materials.put(index, material);
            return material;
        }

        Texture texture(int textureIndex) {
            JsonValue texturesJson = root.get("textures");
            JsonValue imagesJson = root.get("images");
            if (texturesJson == null || imagesJson == null) return null;
            int source = texturesJson.get(textureIndex).getInt("source", -1);
            if (source < 0) return null;
            Texture cached = textures.get(source);
            if (cached != null) return cached;
            JsonValue image = imagesJson.get(source);
            JsonValue view = views.get(image.getInt("bufferView"));
            int offset = view.getInt("byteOffset", 0);
            byte[] encoded = new byte[view.getInt("byteLength")];
            System.arraycopy(data, binStart + offset, encoded, 0, encoded.length);
            Pixmap pixmap = new Pixmap(encoded, 0, encoded.length);
            Texture texture = new Texture(pixmap);
            pixmap.dispose();
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            textures.put(source, texture);
            return texture;
        }

        float[] readVertices(JsonValue prim, int vertexCount) {
            JsonValue attributes = prim.get("attributes");
            float[] pos = readFloats(attributes.getInt("POSITION"), 3);
            JsonValue normalAttr = attributes.get("NORMAL");
            float[] nor = normalAttr != null ? readFloats(normalAttr.asInt(), 3) : null;
            JsonValue uvAttr = attributes.get("TEXCOORD_0");
            float[] uv = uvAttr != null ? readFloats(uvAttr.asInt(), 2) : null;
            float[] out = new float[vertexCount * VERTEX_FLOATS];
            for (int i = 0; i < vertexCount; i++) {
                int o = i * VERTEX_FLOATS;
                out[o] = pos[i * 3];
                out[o + 1] = pos[i * 3 + 1];
                out[o + 2] = pos[i * 3 + 2];
                if (nor != null) {
                    out[o + 3] = nor[i * 3];
                    out[o + 4] = nor[i * 3 + 1];
                    out[o + 5] = nor[i * 3 + 2];
                } else {
                    out[o + 4] = 1f;
                }
                if (uv != null) {
                    out[o + 6] = uv[i * 2];
                    out[o + 7] = uv[i * 2 + 1];
                }
            }
            return out;
        }

        float[] readFloats(int accessorIndex, int components) {
            JsonValue acc = accessors.get(accessorIndex);
            JsonValue view = views.get(acc.getInt("bufferView"));
            int offset = binStart + view.getInt("byteOffset", 0) + acc.getInt("byteOffset", 0);
            int count = acc.getInt("count");
            int stride = view.getInt("byteStride", components * 4);
            float[] out = new float[count * components];
            for (int i = 0; i < count; i++) {
                for (int c = 0; c < components; c++) {
                    out[i * components + c] = buffer.getFloat(offset + i * stride + c * 4);
                }
            }
            return out;
        }

        short[] readIndices(JsonValue prim, int vertexCount) {
            JsonValue indexAttr = prim.get("indices");
            if (indexAttr == null) {
                short[] seq = new short[vertexCount];
                for (int i = 0; i < vertexCount; i++) seq[i] = (short)i;
                return seq;
            }
            JsonValue acc = accessors.get(indexAttr.asInt());
            JsonValue view = views.get(acc.getInt("bufferView"));
            int offset = binStart + view.getInt("byteOffset", 0) + acc.getInt("byteOffset", 0);
            int count = acc.getInt("count");
            int type = acc.getInt("componentType", 5123);
            short[] out = new short[count];
            for (int i = 0; i < count; i++) {
                if (type == 5125) out[i] = (short)buffer.getInt(offset + i * 4);
                else if (type == 5123) out[i] = buffer.getShort(offset + i * 2);
                else out[i] = (short)(buffer.get(offset + i) & 0xff);
            }
            return out;
        }
    }
}
