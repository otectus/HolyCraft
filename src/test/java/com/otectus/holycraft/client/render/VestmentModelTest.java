package com.otectus.holycraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.otectus.holycraft.client.HolyCraftClient;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import org.junit.AfterClass;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.Assert.*;

/** Exercises Minecraft's baked vertex output without a client window, world, or OpenGL context. */
public class VestmentModelTest {
    private static final List<String> GARMENTS = List.of("mitre", "chasuble", "dalmatic");
    private static final double EPSILON = 0.00001;

    @Test public void mitreLeavesTheFaceOpenAndHasTwoRaisedPeaksAndBackRibbons() {
        VestmentModel model = model("mitre");
        List<Vertex> vertices = render(model);
        assertFalse(vertices.isEmpty());
        assertTrue("The head anchor must not retain a vanilla helmet cube", model.head.isEmpty());
        assertTrue("The hat overlay must not retain a vanilla helmet cube", model.hat.isEmpty());
        assertTrue("No front or side geometry may extend below the upper forehead",
                vertices.stream().filter(v -> v.z < 4.0).allMatch(v -> v.y <= -6.75));

        List<Vertex> peaks = vertices.stream().filter(v -> v.y < -14.5).toList();
        assertTrue("A front peak must rise above the scalp", peaks.stream().anyMatch(v -> v.z < -3));
        assertTrue("A separate rear peak must rise above the scalp", peaks.stream().anyMatch(v -> v.z > 3));
        assertTrue("The space between the two peaks stays open",
                vertices.stream().filter(v -> v.y < -10).allMatch(v -> Math.abs(v.z) > 3));

        List<Vertex> hanging = vertices.stream().filter(v -> v.y > -6).toList();
        assertFalse("The mitre includes descending ribbons", hanging.isEmpty());
        assertTrue("The ribbons descend behind the head, never over the face",
                hanging.stream().allMatch(v -> v.z > 4));
        assertTrue("There is a left ribbon", hanging.stream().anyMatch(v -> v.x < -1));
        assertTrue("There is a right ribbon", hanging.stream().anyMatch(v -> v.x > 1));

        model.setAllVisible(false);
        model.body.visible = model.rightArm.visible = model.leftArm.visible = true;
        model.rightLeg.visible = model.leftLeg.visible = true;
        assertTrue("A head garment must not render armor on another slot", render(model).isEmpty());
    }

    @Test public void distinctLayeredGarmentsMoveSleevesWithArmsAndKeepTheTorsoIndependent() {
        VestmentModel chasuble = model("chasuble");
        VestmentModel dalmatic = model("dalmatic");
        assertNotEquals("The garments need distinct silhouettes", points(render(chasuble)), points(render(dalmatic)));
        assertTrue("Dalmatic sleeves extend farther down the arms",
                maximumArmY(dalmatic) > maximumArmY(chasuble) + 2);

        for (String garment : List.of("chasuble", "dalmatic")) {
            VestmentModel model = model(garment);
            model.setAllVisible(false);
            assertTrue(render(model).isEmpty());
            model.body.visible = true;
            Set<Point> torso = points(render(model));
            assertFalse(garment + " has a torso layer", torso.isEmpty());
            model.rightArm.xRot = 0.9F;
            model.leftArm.xRot = -0.9F;
            assertEquals("Swinging an arm cannot drag the torso", torso, points(render(model)));
            model.body.visible = false;
            model.rightArm.visible = true;
            Set<Point> raised = points(render(model));
            assertFalse(garment + " renders an arm layer", raised.isEmpty());
            model.rightArm.xRot = 0;
            assertNotEquals("The sleeve follows the arm pose", raised, points(render(model)));
            model.rightArm.visible = false;
            model.leftArm.visible = true;
            assertFalse(garment + " also has a left sleeve", render(model).isEmpty());
            model.setAllVisible(false);
            model.head.visible = model.hat.visible = model.rightLeg.visible = model.leftLeg.visible = true;
            assertTrue("Chest garments must not include helmet or leg armor", render(model).isEmpty());
        }
    }

    @Test public void everyBakedFaceHasFiniteCoordinatesAndUsesThe64By32Atlas() {
        for (String garment : GARMENTS) {
            List<Vertex> vertices = render(model(garment));
            assertFalse(garment, vertices.isEmpty());
            assertEquals("Minecraft emits complete quads", 0, vertices.size() % 4);
            for (Vertex vertex : vertices) {
                assertTrue(garment + " has finite positions", Double.isFinite(vertex.x)
                        && Double.isFinite(vertex.y) && Double.isFinite(vertex.z));
                assertTrue(garment + " U stays inside the atlas", vertex.u >= 0 && vertex.u <= 1);
                assertTrue(garment + " V stays inside the atlas", vertex.v >= 0 && vertex.v <= 1);
                assertEquals("U preserves native texel boundaries", Math.rint(vertex.u * 64), vertex.u * 64, EPSILON);
                assertEquals("V preserves native texel boundaries", Math.rint(vertex.v * 32), vertex.v * 32, EPSILON);
                assertEquals("Face normals are normalized", 1,
                        vertex.nx * vertex.nx + vertex.ny * vertex.ny + vertex.nz * vertex.nz, EPSILON);
            }
        }
        assertThrows(IllegalArgumentException.class, () -> VestmentModel.layer("unknown"));
    }

    @Test public void independentBakesDoNotSharePoseOrChildVisibility() {
        LayerDefinition definition = VestmentModel.layer("mitre");
        VestmentModel first = new VestmentModel(definition.bakeRoot());
        VestmentModel second = new VestmentModel(definition.bakeRoot());
        first.young = second.young = false;
        Set<Point> untouched = points(render(second));
        first.head.xRot = 0.6F;
        first.head.y = 5;
        first.head.getAllParts().filter(part -> part != first.head).forEach(part -> part.visible = false);
        assertTrue(render(first).isEmpty());
        assertEquals("A new bake retains its own untouched child geometry", untouched, points(render(second)));
    }

    @Test public void cachedModelAcceptsSuccessiveHumanoidPosesWithoutRetainingThePreviousWearer() {
        VestmentModel cached = model("mitre");
        VestmentModel neutral = model("mitre");
        Set<Point> baseline = points(render(neutral));
        neutral.copyPropertiesTo(cached);
        assertEquals(baseline, points(render(cached)));

        VestmentModel previousWearer = model("mitre");
        previousWearer.young = true;
        previousWearer.crouching = true;
        previousWearer.head.xRot = 0.35F;
        previousWearer.head.yRot = 0.7F;
        previousWearer.head.y = 3;
        previousWearer.copyPropertiesTo(cached);
        assertNotEquals("The supplied wearer pose and child scaling are actually used", baseline, points(render(cached)));
        neutral.copyPropertiesTo(cached);
        assertFalse(cached.young);
        assertFalse(cached.crouching);
        assertEquals("Returning to an adult replaces all previous pose state", baseline, points(render(cached)));
        // Exercise our model's inherited visibility behavior; Forge's slot-copy hook requires its launch transforms.
        cached.setAllVisible(false);
        assertTrue("Hiding the cached model suppresses all child geometry", render(cached).isEmpty());
        cached.head.visible = cached.hat.visible = true;
        assertEquals("Showing the next head slot restores every child without stale state", baseline, points(render(cached)));
    }

    @Test public void clientEventsRegisterEveryDistinctLayerAndAHeadlessReloadCallback() {
        Map<ModelLayerLocation, Supplier<LayerDefinition>> layers = new HashMap<>();
        HolyCraftClient.onRegisterLayerDefinitions(new EntityRenderersEvent.RegisterLayerDefinitions() {
            @Override public void registerLayerDefinition(ModelLayerLocation location, Supplier<LayerDefinition> supplier) {
                assertNull("A layer must be registered exactly once", layers.put(location, supplier));
            }
        });
        for (String garment : GARMENTS) {
            Supplier<LayerDefinition> supplier = layers.get(VestmentClientExtensions.location(garment));
            assertNotNull("The client event must register " + garment, supplier);
            VestmentModel registered = new VestmentModel(supplier.get().bakeRoot());
            registered.young = false;
            assertEquals("Layer lookup bakes the requested garment", points(render(model(garment))), points(render(registered)));
        }

        List<PreparableReloadListener> listeners = new ArrayList<>();
        HolyCraftClient.onRegisterReloadListeners(new RegisterClientReloadListenersEvent(null) {
            @Override public void registerReloadListener(PreparableReloadListener listener) {
                listeners.add(listener);
            }
        });
        assertEquals(1, listeners.size());
        assertTrue(listeners.get(0) instanceof ResourceManagerReloadListener);
        // Invalidating unloaded models must be safe before any Minecraft render context exists.
        ((ResourceManagerReloadListener) listeners.get(0)).onResourceManagerReload(null);
        ((ResourceManagerReloadListener) listeners.get(0)).onResourceManagerReload(null);
    }

    /** Review artifacts contain the actual baked, posed output, including per-face UVs and normals. */
    @AfterClass public static void exportBakedReviewMeshes() throws IOException {
        Path directory = Path.of("build", "agent-handoff", "vestment-render");
        Files.createDirectories(directory);
        for (String garment : GARMENTS) {
            VestmentModel model = model(garment);
            writeObj(directory.resolve(garment + "-rest.obj"), render(model));
            model.head.xRot = 0.2F;
            model.head.yRot = 0.45F;
            model.rightArm.xRot = -0.8F;
            model.leftArm.xRot = 0.7F;
            model.body.xRot = 0.15F;
            writeObj(directory.resolve(garment + "-posed.obj"), render(model));
        }
    }

    private static VestmentModel model(String garment) {
        VestmentModel model = new VestmentModel(VestmentModel.layer(garment).bakeRoot());
        model.young = false;
        return model;
    }

    private static double maximumArmY(VestmentModel model) {
        model.setAllVisible(false);
        model.leftArm.visible = model.rightArm.visible = true;
        return render(model).stream().mapToDouble(vertex -> vertex.y).max().orElseThrow();
    }

    private static List<Vertex> render(VestmentModel model) {
        Capture capture = new Capture();
        model.renderToBuffer(new PoseStack(), capture, 0xF000F0, 0, 1, 1, 1, 1);
        return capture.vertices;
    }

    private static Set<Point> points(List<Vertex> vertices) {
        Set<Point> points = new HashSet<>();
        for (Vertex vertex : vertices) points.add(new Point(Math.round(vertex.x / EPSILON),
                Math.round(vertex.y / EPSILON), Math.round(vertex.z / EPSILON)));
        return points;
    }

    private static void writeObj(Path file, List<Vertex> vertices) throws IOException {
        StringBuilder obj = new StringBuilder("# Actual Minecraft baked ModelPart output; units are texels. Y is up; Z is forward.\n");
        for (Vertex v : vertices) obj.append(String.format(Locale.ROOT, "v %.6f %.6f %.6f%n", v.x, -v.y, -v.z));
        for (Vertex v : vertices) obj.append(String.format(Locale.ROOT, "vt %.6f %.6f%n", v.u, 1 - v.v));
        for (Vertex v : vertices) obj.append(String.format(Locale.ROOT, "vn %.6f %.6f %.6f%n", v.nx, -v.ny, -v.nz));
        for (int i = 0; i < vertices.size(); i += 4) {
            obj.append("f");
            for (int j = 1; j <= 4; j++) obj.append(' ').append(i + j).append('/').append(i + j).append('/').append(i + j);
            obj.append('\n');
        }
        Files.writeString(file, obj);
    }

    private record Point(long x, long y, long z) {}
    private record Vertex(double x, double y, double z, double u, double v, double nx, double ny, double nz) {}

    private static final class Capture implements VertexConsumer {
        private final List<Vertex> vertices = new ArrayList<>();
        private double x, y, z, u, v, nx, ny, nz;
        @Override public VertexConsumer vertex(double x, double y, double z) {
            // ModelPart emits block units; assertions use familiar Minecraft texel coordinates.
            this.x = x * 16; this.y = y * 16; this.z = z * 16; return this;
        }
        @Override public VertexConsumer color(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer uv(float u, float v) { this.u = u; this.v = v; return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { nx = x; ny = y; nz = z; return this; }
        @Override public void endVertex() { vertices.add(new Vertex(x, y, z, u, v, nx, ny, nz)); }
        @Override public void defaultColor(int red, int green, int blue, int alpha) {}
        @Override public void unsetDefaultColor() {}
    }
}
